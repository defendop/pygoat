"""
Regression test: challenge/views.py must not pass shell=True or a shell string
to subprocess.Popen.  The fix must use a list of arguments and shell=False (or omit shell).
"""
import ast
import sys


def test_popen_calls_use_list_not_shell_string():
    with open("challenge/views.py") as f:
        source = f.read()

    tree = ast.parse(source)

    violations = []
    for node in ast.walk(tree):
        # Look for subprocess.Popen(...) calls
        if not isinstance(node, ast.Call):
            continue
        func = node.func
        # Match subprocess.Popen or Popen
        is_popen = (
            (isinstance(func, ast.Attribute) and func.attr == "Popen") or
            (isinstance(func, ast.Name) and func.id == "Popen")
        )
        if not is_popen:
            continue

        # The first positional argument must be a list literal, not a string / f-string
        if node.args:
            first_arg = node.args[0]
        else:
            # keyword 'args='
            first_arg = next((kw.value for kw in node.keywords if kw.arg == "args"), None)

        if first_arg is None:
            violations.append(f"line {node.lineno}: Popen called with no command argument")
            continue

        if not isinstance(first_arg, (ast.List, ast.Tuple)):
            violations.append(
                f"line {node.lineno}: Popen first arg is not a list literal "
                f"(type={type(first_arg).__name__})"
            )

        # shell=True must NOT be present
        for kw in node.keywords:
            if kw.arg == "shell" and isinstance(kw.value, ast.Constant) and kw.value.value is True:
                violations.append(f"line {node.lineno}: Popen called with shell=True")

    assert not violations, "Unsafe Popen usage found:\n" + "\n".join(violations)


if __name__ == "__main__":
    test_popen_calls_use_list_not_shell_string()
    print("PASSED")
