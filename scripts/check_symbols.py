"""Check all packed native ELF files against their actual DWARF companions."""
from pathlib import Path
import struct
import sys
from zipfile import ZipFile, ZIP_DEFLATED


def sections(data):
    if data[:4] != b"\x7fELF" or data[5] != 1 or data[4] not in (1, 2):
        raise ValueError("Expected Android ELF")
    wide = data[4] == 2
    table, = struct.unpack_from("<Q" if wide else "<I", data, 40 if wide else 32)
    size, count, strings = struct.unpack_from("<HHH", data, 58 if wide else 46)
    def section(idx):
        return struct.unpack_from("<IIQQQQ" if wide else "<IIIIII", data, table + idx * size)
    base = section(strings)[4]
    result = {}
    for i in range(count):
        name, kind, _, _, offset, length = section(i)
        name = data[base + name:data.index(b"\0", base + name)].decode()
        if kind != 8:
            result[name] = data[offset:offset + length]
    return result


def build_id(parts):
    note = parts[".note.gnu.build-id"]
    namesz, length, kind = struct.unpack_from("<III", note)
    if (namesz, kind, note[12:16]) != (4, 3, b"GNU\0") or length < 8 or len(note) < 16 + length:
        raise ValueError("Missing ELF build ID")
    return note[16:16 + length].hex()


def check(path, output):
    symbols = {}
    with ZipFile(path) as z:
        names = set(z.namelist())
        for dep, version in (("graphics_graphics-path", "1.0.1"), ("datastore_datastore-core", "1.1.1")):
            if z.read("base/root/META-INF/androidx." + dep + ".version").decode().strip() != version:
                raise ValueError("Update pinned JNI sources for " + dep)
        for name in sorted(names):
            parts = name.split("/")
            if len(parts) != 4 or parts[1] != "lib" or not name.endswith(".so"):
                continue
            key = "/".join(parts[-2:])
            binary = sections(z.read(name))
            meta = "BUNDLE-METADATA/com.android.tools.build.debugsymbols/" + key + ".dbg"
            if meta not in names:
                raise ValueError("Missing full symbols for " + name)
            data = z.read(meta)
            debug = sections(data)
            identity = build_id(binary)
            if identity != build_id(debug) or not all(debug.get(n) for n in (".symtab", ".debug_info", ".debug_line")):
                raise ValueError("Wrong or incomplete debug data for " + name)
            print(key, identity)
            symbols[key + ".dbg"] = data
        for abi in ("arm64-v8a", "armeabi-v7a", "x86", "x86_64"):
            for lib in ("libandroidx.graphics.path.so", "libdatastore_shared_counter.so"):
                if abi + "/" + lib + ".dbg" not in symbols:
                    raise ValueError("Missing native library for " + abi + " " + lib)
    with ZipFile(output, "w", ZIP_DEFLATED) as archive:
        for key, data in symbols.items():
            archive.writestr(key, data)
    print("Verified", len(symbols), "matching native symbol files")


if __name__ == "__main__":
    check(Path(sys.argv[1]), Path(sys.argv[2]))
