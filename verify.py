"""Run from the root of Draw. Uses only Python's standard library, Git and a JDK."""
import hashlib
import io
import subprocess
import tempfile
import zipfile
import xml.etree.ElementTree as ET
from pathlib import Path

from verify_uml import inspect

def git(*args):
    return subprocess.check_output(["git", *args])

def reference(name):
    for prefix in ("refs/heads/", "refs/remotes/origin/"):
        ref = prefix + name
        if subprocess.run(["git","show-ref","--verify","--quiet",ref]).returncode == 0:
            return ref
    raise ValueError(f"Missing branch {name}. Use a full clone of the repository.")

stages = ["lab0","lab1","lab2","lab3","lab4","lab5-analysis","lab5-design","lab5"]

def check_diagrams(root,lab):
    folder = root / "uml" / f"Lab{lab}"
    for path in (folder / f"Lab{lab}.asta", folder / "structure.png"):
        if not path.is_file() or path.stat().st_size == 0:
            raise ValueError(f"Missing diagram: {path}")

def verify(n):
    branch = stages[n]
    ref = reference(branch)
    print(branch, git("rev-parse","--short",ref).decode().strip(), flush=True)
    if n:
        subprocess.run(["git","merge-base","--is-ancestor",reference(stages[n-1]),ref],check=True)
    if n in (5,6):
        paths = git("diff","--name-only",reference(stages[n-1]),ref).decode().splitlines()
        if not paths or any(not p.startswith("uml/Lab5/") or not p.endswith((".puml",".svg")) for p in paths):
            raise ValueError(paths)
    if n < 2:
        # Pin the original paths, modes and Git blob IDs without requiring a private tag.
        files = [line for line in git("ls-tree","-r",ref).splitlines() if line.endswith(b".java")]
        if hashlib.sha256(b"\n".join(files)).hexdigest() != "fca166750cb387f3f9003e3d8b945a556ec1f07696559523a1d31f8687156f5d":
            raise ValueError("Original Java sources differ")
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        with zipfile.ZipFile(io.BytesIO(git("archive","--format=zip",ref))) as archive:
            archive.extractall(root)
        for src in (root/"uml").rglob("*.puml"):
            if src.parent.name=="Lab0":
                if n != 7:
                    continue
                svg = root/"uml"/"ArchiveSVG"/(src.stem+".svg")
            else:
                svg = src.with_suffix(".svg")
            ET.parse(svg)
            if "Syntax Error" in svg.read_text(encoding="utf-8"):
                raise ValueError(svg)
            if src.parent.name not in ("Lab0","Original") and "FillableShape" in src.read_text(encoding="utf-8"):
                raise ValueError(src)
        def run(*cmd):
            subprocess.run(cmd,cwd=root,check=True)
        sources = sorted(root.glob("*/*.java"))
        compiler = ["javac","--release","17","-encoding","UTF-8"]
        if n>=2:
            for lab in range(2,min(n,4)+1):
                check_diagrams(root,lab)
            if n==7:
                check_diagrams(root,5)
            core = [p for p in sources if p.parent.name in ("logic","shapes")]
            # Do not let javac compile dependencies implicitly from other source folders.
            (root/"empty").mkdir()
            isolated = [*compiler,"--limit-modules","java.base","-sourcepath","empty"]
            run(*isolated,"-classpath","empty","-d","model",*core)
            if n==2:
                # The adapter is a client of the complete compiled model.
                run(*isolated,"-classpath","model","-d","adapter",
                    *(p for p in sources if p.parent.name=="actions"))
            if n>=3 and not (root/"logic"/"History.java").exists():
                raise ValueError("Missing History")
            if n>=4:
                run(*isolated,"-classpath","model","-d","app-classes",
                    *(p for p in sources if p.parent.name=="app"))
                run(*isolated,"-classpath","empty","-d","core",
                    *(p for p in sources if p.parent.name not in ("gui","tests")))
            if any("FillableShape" in p.read_text(encoding="utf-8") for p in sources):
                raise ValueError("Unexpected historical type")
            if (root/"shapes"/"Polygon.java").exists() != (n==7):
                raise ValueError("Polygon stage")
        else:
            smoke = root/"Smoke.java"
            smoke.write_text("""import logic.Drawing;
import shapes.Line;
public class Smoke {
    public static void main(String[] args) {
        Drawing d = new Drawing(new java.awt.Dimension(100,100));
        Line l = new Line(2,3);
        d.insertShape(l);
        if(d.nShapes()!=1 || d.iterator().next()!=l) throw new AssertionError();
        d.removeShape(l);
        if(d.nShapes()!=0) throw new AssertionError();
        System.out.println("Original smoke PASS");
    }
}
""", encoding="utf-8")
            sources.append(smoke)
        run(*compiler,"-d","out",*sources)
        if n in (2, 3, 4, 7):
            inspect(root, 5 if n == 7 else n)
        run("java","-Djava.awt.headless=true","-cp","out","tests.AllTests" if n>=2 else "Smoke")

if __name__=="__main__":
    for number in range(8):
        verify(number)
    git("diff","--exit-code",reference("lab5"),reference("main"))
    git("diff","--exit-code",reference("lab4"),reference("lab5"),"--",
        "gui","app","logic","view",":(exclude)view/PolygonTool.java")
    diamond = reference("experiment-diamond")
    subprocess.run(["git", "merge-base", "--is-ancestor", reference("main"), diamond], check=True)
    changes = git("diff", "--name-only", reference("main"), diamond).decode().splitlines()
    if set(changes) != {"shapes/Diamond.java", "view/DiamondTool.java", "setup/Catalog.java"}:
        raise ValueError(f"Unexpected extension changes: {changes}")
    print("All stages PASS. lab5 and main have identical trees.")
