"""Prints source context: python tools/i18n/ctx.py <path below supernaturalbloodlines/>:<line>[:<before>] ..."""
import sys
sys.stdout.reconfigure(encoding="utf-8")
B = "src/main/java/net/ofatech/supernaturalbloodlines/"
for a in sys.argv[1:]:
    p = a.split(":")
    f, l, n = p[0], int(p[1]), int(p[2]) if len(p) > 2 else 6
    lines = open(B + f, encoding="utf-8").read().split("\n")
    print(f"--- {f}:{l}")
    for i in range(max(0, l - n - 1), min(len(lines), l + 1)):
        print(f"{i + 1}: {lines[i]}")
