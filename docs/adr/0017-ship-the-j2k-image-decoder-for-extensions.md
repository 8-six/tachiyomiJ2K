---
id: 0017-ship-the-j2k-image-decoder-for-extensions
type: adr
status: accepted
scope: repo
updated: 2026-12-22
supersedes: none
superseded_by: none
---

# 0017 Ship the J2K image decoder for extensions

Date: 2026-12-22. Accepted by the owner on 2026-12-22.

## Context

J2K ships `ca.mpreg:imagedecoder`, and extensions may call it through the app's class loader. Of 110
sampled Keiyoushi extensions, one does: GalleryEpic. Without the library it cannot decode its pages.

## Decision

- Add `ca.mpreg:imagedecoder:18`, J2K's version (MIT), to `:app` as `runtimeOnly`. No Tachi code
  calls it; Coil and the platform keep decoding the app's own images.
- Keep its classes and members in R8, for the extensions and for its native code.

## Consequences

- The native library is stored uncompressed, 4.6 to 7.8 MiB per ABI. The arm64-v8a release grows
  from 19,562 to 25,626 KiB and the universal one from 24,478 to 50,110 KiB, under the 64 MiB budget
  of [ADR 0004](0004-cap-apk-size-at-64-mib.md). The per-ABI APKs carry one copy only.
- Update it together with J2K's version, since extensions are built against that API.
