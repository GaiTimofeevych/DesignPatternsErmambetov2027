"""Check Draw's structural PlantUML arrows against the compiled classes for one stage."""
import re
import subprocess

ARROW = re.compile(r'^\s*(\w+)\s+("[^"]+"\s+)?([.<*>|\-]+)\s+(?:"[^"]+"\s+)?(\w+)(?:\s*:.*)?$')
KINDS = {"..>":"uses", "-->":"field", "*--":"field", "*-->":"field", "<-->":"both",
         "<|--":"extends", "--|>":"extends", "<|..":"implements", "..|>":"implements"}


def links(path):
    text = path.read_text(encoding="utf-8")
    if not re.search(r'(?m)^\s*(?:class|interface|abstract class|component) ', text):
        return
    names = {}
    for _, name, alias in re.findall(
            r'(class|interface|component) "([^"]+)" as (\w+)', text):
        names[alias] = name.split("\\n")[0].split("<")[0]
    for line in text.splitlines():
        match = ARROW.fullmatch(line)
        if not match:
            if re.match(r'^\s*\w+\s+(?:"[^"]+"\s+)?[.*<>|\-]{2,}', line):
                raise ValueError(f"{path}: unsupported arrow {line}")
            continue
        a, _, arrow, b = match.groups()
        kind = KINDS[arrow]
        a, b = names.get(a, a), names.get(b, b)
        if arrow.startswith("<|"):
            a, b = b, a
        if kind == "both":
            yield b, "field", a
            kind = "field"
        yield a, kind, b


def inspect(root, lab):
    out = root / "out"
    classes = sorted(".".join(p.relative_to(out).with_suffix("").parts) for p in out.rglob("*.class"))

    def run(*cmd):
        return subprocess.check_output(cmd, encoding="utf-8", errors="replace", cwd=root)

    # javap includes private field types and the generic arguments of collections.
    info = run("javap", "-p", "-classpath", "out", *classes)
    members = {}
    for heading, body in re.findall(r'(?m)^([^\n]*\b(?:class|interface) [^\n]+) \{\r?\n([^}]*)}', info):
        key = re.search(r'(?:class|interface) ([\w.$]+)', heading)[1]
        members[key] = (heading, "\n".join(line for line in body.splitlines() if "(" not in line))
    refs = set(re.findall(r'(?m)^\s*([\w.$]+)\s+->\s+([\w.$]+)\s+', run(
        "jdeps", "-verbose:class", "-filter:none", "out")))
    # PanelCheck belongs to the Swing package to exercise package-private UI elements.
    prod = {c for c in classes if not c.startswith(("tests.", "gui.PanelCheck"))}
    packages = {(a.split(".")[0], b.split(".")[0]) for a, b in refs if a in prod and b in prod}
    packages = {(a, b) for a, b in packages if a != b}

    def resolve(label):
        if label == "Iterable":
            return "java.lang.Iterable"
        if label == "FilesStore.DISK":
            return "app.FilesStore$1"
        suffix = label.replace(".", "$")
        matches = [c for c in classes if c.endswith(("."+suffix, "$"+suffix))]
        if len(matches) != 1:
            raise ValueError(f"{label}: {matches}")
        return matches[0]

    def valid(source, kind, target):
        if source[0].islower():
            return (source, target) in packages
        a, b = resolve(source), resolve(target)
        header, fields = members[a]
        token = r'(?<![\w.$])' + re.escape(b) + r'(?![\w.$])'
        if kind == "field":
            return re.search(token, fields)
        if kind in ("extends", "implements"):
            return re.search(r'\b'+kind+r' .*?'+token, header)
        # Work performed in an anonymous listener or SwingWorker belongs to its enclosing class.
        return (a, b) in refs or any((c, b) in refs and re.fullmatch(re.escape(a)+r'\$\d+', c) for c in classes)

    dirs = [root / "uml" / f"Lab{lab}"]
    if lab == 5:
        dirs.append(root / "uml" / "Final")
    checked = 0
    for directory in dirs:
        if not (directory / "components.puml").is_file():
            raise ValueError(f"Missing package diagram in {directory}")
    issues = []
    for path in sorted(p for directory in dirs for p in directory.glob("*.puml")):
        rows = list(links(path))
        if path.stem == "components":
            displayed = {(a, b) for a, _, b in rows}
            if packages != displayed:
                issues.append(f"{path}: package difference {packages ^ displayed}")
        for a, k, b in rows:
            if not valid(a, k, b):
                issues.append(f"{path.name}: {a} {k} {b}")
            checked += 1
    if not checked or issues:
        raise ValueError(f"Lab{lab}, {checked} edges: {issues}")
    print(f"Lab{lab} UML: {checked} structural links checked, {len(packages)} package dependencies")
