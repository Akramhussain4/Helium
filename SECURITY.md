# Security

Report vulnerabilities privately with GitHub's
[private vulnerability reporting](https://github.com/Akramhussain4/Helium/security/advisories/new), not in a public
issue. Include the input that triggers the problem and the platform you ran it on.

Fixes go into the latest release only.

## What counts

- Input that crashes the parser, makes it hang or uses far more memory than its size explains. Some input takes
  quadratic time or memory because the spec's algorithm does, as the [README](README.md#parsing-untrusted-html)
  describes; worse than that is a bug.
- A tree or serialized HTML that differs from what the spec says in a way that could get past a sanitizer built on
  Helium.

Helium keeping scripts and event handlers in the tree is not a vulnerability: it is a parser, not a sanitizer.
