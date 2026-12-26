"""The main screens at a tall phone's size: Portuguese and dark, then English and light, then at full size.

Needs Android 13+ (API 33) for `cmd locale set-app-locales`; the qa-emulator api input defaults to 34.
"""

import sys
import time

sys.path.insert(0, "e2e/qa/frames")
sys.path.insert(0, str(__import__("pathlib").Path(__file__).parent))

import compare  # noqa: E402
from bridge import shell  # noqa: E402
from device import TRUE_SCREEN  # noqa: E402
from fixtures import NOVEL, step  # noqa: E402
from seed import seed  # noqa: E402

LIBRARY, RECENTS, BROWSE = "^(Library|Biblioteca)$", "^(Recents|Recentes)$", "^(Browse|Navegar)$"
MORE = "^(More options|Mais opções)$"
READ = "^(Start reading|Continue.*|Começar a ler|Continuar.*)$"
MIN_API = 33
NOVEL_PATTERN = f"^{NOVEL}($|,)"
# Keep the tap centre clear of the top app bar and the bottom system bar: on 636x1386 the system bar starts at 1318.
TAP_TOP = 0.12
TAP_BOTTOM = 0.94
SCROLL_TRIES = 8


def tappable_novel(device):
    last = None
    for _ in range(SCROLL_TRIES):
        last = device.find(NOVEL_PATTERN)
        if last is not None:
            _, y = last
            if device.height * TAP_TOP <= y <= device.height * TAP_BOTTOM:
                return last
            direction = (0.5, 0.75, 0.5, 0.2) if y > device.height * TAP_BOTTOM else (0.5, 0.2, 0.5, 0.75)
        else:
            direction = (0.5, 0.75, 0.5, 0.2)
        device.swipe(*direction, wait=1)
    raise LookupError(f"{NOVEL} did not reach a tappable centre; last centre: {last}")


def require_locale_support() -> None:
    raw = shell("getprop ro.build.version.sdk").strip()
    try:
        api = int(raw)
    except ValueError:
        raise RuntimeError(
            f"perf_screens needs Android 13+ (API {MIN_API}) for cmd locale set-app-locales; "
            f"could not read ro.build.version.sdk (got {raw!r}); the qa-emulator api input defaults to 34"
        ) from None
    if api < MIN_API:
        raise RuntimeError(
            f"perf_screens needs Android 13+ (API {MIN_API}) for cmd locale set-app-locales; "
            f"device is API {api}; the qa-emulator api input defaults to 34"
        )


def run(device) -> None:
    require_locale_support()
    seed(device)

    def tab(name: str) -> None:
        compare.restart(device)
        device.tap(name, wait=4)

    def details() -> None:
        tab(LIBRARY)
        device.tap(compare.BLUE, wait=5)

    def library():
        tab(LIBRARY)

    def recents():
        tab(RECENTS)

    def browse():
        tab(BROWSE)

    def folded():
        details()

    def unfolded():
        details()
        device.tap("A synthetic series", wait=3)

    def manga():
        details()
        device.tap(READ, wait=6)
        device.tap_at(0.5, 0.5, wait=2)

    def novel():
        tab(BROWSE)
        device.tap("Local source|Fonte local", wait=5)
        point = tappable_novel(device)
        device.tap_at(*point, wait=4)
        device.tap(READ, wait=6)
        device.tap_at(0.5, 0.5, wait=2)

    def settings():
        tab(LIBRARY)
        device.tap(MORE, wait=2)
        device.tap("^(Settings|Configurações|Ajustes)$", wait=4)

    def edit():
        details()
        device.tap(MORE, wait=2)
        device.tap("^(Edit|Editar)$", wait=4)

    screens = (("library", library), ("recents", recents), ("browse", browse), ("details", folded),
               ("details-unfolded", unfolded), ("reader", manga), ("novel", novel), ("settings", settings),
               ("edit-sheet", edit))

    def film_free(prefix: str, names=None) -> None:
        for name, reach in screens:
            if names is None or name in names:
                step(device, f"{prefix}-{name}", reach)

    device.locale("pt-BR")
    film_free("pt-dark")
    device.locale("")
    device.dark(False)
    film_free("en-light")
    device.locale("pt-BR")
    device.dark(True)
    device.size(*TRUE_SCREEN)
    film_free("true", ("library", "recents", "details", "reader", "settings", "edit-sheet"))
