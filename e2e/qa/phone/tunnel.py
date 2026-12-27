"""Reaches a phone on a tailnet from a machine without a network device: scans it and forwards local ports to it.

Needs `tailscaled --tun=userspace-networking --socks5-server=localhost:1055` and PHONE_IP in the environment.
    tunnel.py scan 30000 50000        lists the open ports
    tunnel.py fwd 15002:<port>        then: adb connect 127.0.0.1:15002
"""
import asyncio
import struct
import sys

PHONE = __import__("os").environ["PHONE_IP"]

async def dial(port):
    reader, writer = await asyncio.open_connection("127.0.0.1", 1055)
    try:
        writer.write(b"\x05\x01\x00")
        await reader.readexactly(2)
        writer.write(b"\x05\x01\x00\x01" + bytes(map(int, PHONE.split("."))) + struct.pack(">H", port))
        reply = await reader.readexactly(10)
        if reply[1]:
            raise ConnectionError(reply[1])
        return reader, writer
    except BaseException:
        writer.close()
        raise

async def scan(low, high):
    gate, found = asyncio.Semaphore(300), []
    async def probe(port):
        async with gate:
            try:
                _, writer = await asyncio.wait_for(dial(port), 4)
                writer.close()
                found.append(port)
            except Exception:
                pass
    await asyncio.gather(*(probe(p) for p in range(low, high)))
    print("open:", sorted(found))

async def pipe(source, sink):
    try:
        while data := await source.read(65536):
            sink.write(data)
            await sink.drain()
    finally:
        sink.close()

async def forward(pairs):
    for local, remote in pairs:
        async def handle(reader, writer, remote=remote):
            try:
                far_reader, far_writer = await dial(remote)
            except Exception:
                writer.close()
                return
            await asyncio.gather(pipe(reader, far_writer), pipe(far_reader, writer), return_exceptions=True)
        await asyncio.start_server(handle, "127.0.0.1", local)
    await asyncio.Event().wait()

if sys.argv[1] == "scan":
    asyncio.run(scan(int(sys.argv[2]), int(sys.argv[3])))
else:
    asyncio.run(forward([tuple(map(int, a.split(":"))) for a in sys.argv[2:]]))
