# OpenSpec workspace

The capability baseline is in `specs/multi-repository-execution/spec.md`.
The initial implementation change is in `changes/add-multi-repository-execution/`.

Suggested workflow:

```shell
openspec list
openspec show add-multi-repository-execution
openspec validate add-multi-repository-execution --strict
```

After implementation and validation are complete, update the capability spec and archive the accepted change using the installed OpenSpec CLI workflow.
