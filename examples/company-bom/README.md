# company-bom example

A BOM with the approved dependency versions of an organization. It needs no toolkit plugin.

Run it from this directory with JDK 21 or later:

```bash
../../gradlew publish
```

It is published to `build/repository`. [Enforcing a BOM](../../docs/bom.md) explains how projects use it.
