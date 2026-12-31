"""build_mod.py <mod folder> <jar name>: compiles a Fabric 26.3 mod with the files already on this PC.

26.3 is not obfuscated, so javac against the game jar is enough: no Loom, no mappings, nothing downloaded.
The game, loader and library jars are read from the Modrinth app's shared folder and never changed.
"""

import json
import os
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

TOOL = Path(__file__).resolve().parent
ROOT = TOOL.parent
META = Path(os.environ["APPDATA"]) / "ModrinthApp" / "meta"
VERSION = "26.3-0.20.1"
JDK = Path("C:/Program Files/Eclipse Adoptium/jdk-25.0.4.101-hotspot/bin")


def library_jars():
    version = json.loads((META / "versions" / VERSION / f"{VERSION}.json").read_text(encoding="utf-8"))

    for library in version["libraries"]:
        group, name, number, *rest = library["name"].split(":")
        suffix = "-" + rest[0] if rest else ""
        path = META / "libraries" / group.replace(".", "/") / name / number / f"{name}-{number}{suffix}.jar"

        if path.is_file():
            yield path


def own_tweaks(mod):
    """Tweak files of the mod itself and of the ported mods it depends on."""
    metadata = json.loads((mod / "src/main/resources/fabric.mod.json").read_text(encoding="utf-8"))
    folders = [mod, *(ROOT / "mods" / name for name in metadata.get("depends", {}))]

    if mod.name == "testdriver":
        folders += sorted((ROOT / "mods").iterdir())

    return [path for folder in folders for path in (folder / "src/main/resources").glob("*.classtweaker")]


def widened_game(mod):
    """The game classes opened up by Fabric API, the library's tweak file and the mod's own, made again when those change."""
    library = ROOT / "lib/src/main/resources/wdmlib.classtweaker"
    own = [path for path in own_tweaks(mod) if path != library]
    names = "".join("-" + path.stem for path in own)
    made = ROOT / "cache" / f"game-widened{names}.jar"
    sources = [*sorted((ROOT / "libs" / "fabric-api").glob("*.jar")), library, *own]
    newest = max(path.stat().st_mtime for path in [*sources, TOOL / "Widen.java"])

    if not made.is_file() or made.stat().st_mtime < newest:
        made.parent.mkdir(exist_ok=True)
        asm = META / "libraries/org/ow2/asm/asm/9.10.1/asm-9.10.1.jar"
        subprocess.run([str(JDK / "java.exe"), "-cp", str(asm), str(TOOL / "Widen.java"),
                        str(META / "versions" / VERSION / f"{VERSION}.jar"), str(made), *map(str, sources)], check=True)

    return made


def class_path(mod):
    jars = [widened_game(mod), META / "versions" / VERSION / f"{VERSION}.jar"]
    jars += library_jars()
    jars += sorted((ROOT / "libs").glob("*.jar"))
    jars += sorted((ROOT / "libs" / "fabric-api").glob("*.jar"))
    # only needed to compile the hooks for them; tool/run.sh does not put these into the test game
    jars += sorted((ROOT / "libs" / "compile").glob("*.jar"))
    return jars


def nested_jar(mod):
    """The shared library, for mods that ask for it: on the class path and inside the finished jar."""
    metadata = json.loads((mod / "src/main/resources/fabric.mod.json").read_text(encoding="utf-8"))

    if "wdmlib" not in metadata["depends"] or mod.parent.name == "teststub":
        return None

    return sorted((ROOT / "lib" / "build").glob("wdmlib-*.jar"))[-1]


def extra_classes(mod, library):
    """The test driver sees the library and every ported mod; a mod sees only the library."""
    if mod.name == "testdriver":
        return [ROOT / "lib/build/classes", *sorted((ROOT / "mods").glob("*/build/classes"))]

    if mod.parent.name == "teststub":
        return [ROOT / "testdriver/build/classes", ROOT / "lib/build/classes"]

    metadata = json.loads((mod / "src/main/resources/fabric.mod.json").read_text(encoding="utf-8"))
    needed = [ROOT / "mods" / name / "build/classes" for name in {**metadata["depends"], **metadata.get("suggests", {})}]
    return [*([library] if library else []), *(path for path in needed if path.is_dir())]


def main():
    mod = Path(sys.argv[1]).resolve()
    library = nested_jar(mod)
    out = mod / "build"
    classes = out / "classes"
    shutil.rmtree(classes, ignore_errors=True)
    classes.mkdir(parents=True)

    sources = [str(path) for path in (mod / "src/main/java").rglob("*.java")]
    arguments = ["-encoding", "UTF-8", "--release", "25", "-proc:none", "-implicit:none",
                 "-sourcepath", str(ROOT / "stubs"), "-Xlint:deprecation", "-Xmaxerrs", "3000",
                 "-cp", ";".join(str(jar) for jar in [*class_path(mod), *extra_classes(mod, library)]), "-d", str(classes), *sources]
    argument_file = out / "javac.args"
    argument_file.write_text("\n".join('"' + a.replace("\\", "/") + '"' for a in arguments), encoding="utf-8")
    done = subprocess.run([str(JDK / "javac.exe"), f"@{argument_file}"])

    if done.returncode != 0:
        sys.exit(done.returncode)

    jar = out / sys.argv[2]

    with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as archive:
        for base in (classes, mod / "src/main/resources"):
            for path in sorted(base.rglob("*")):
                if path.is_file():
                    archive.write(path, path.relative_to(base).as_posix())

        if library:
            # the name fabric.mod.json lists under "jars"
            archive.write(library, "META-INF/jars/wdmlib.jar")

        if (mod / "LICENSE").is_file():
            archive.write(mod / "LICENSE", f"LICENSE_{mod.name}")

    print("built", jar, jar.stat().st_size)


main()
