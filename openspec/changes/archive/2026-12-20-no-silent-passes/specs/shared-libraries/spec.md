# Spec Delta

## ADDED Requirements

### Requirement: Ambiguous YAML values

`yaml-utils` SHALL find unquoted values that YAML 1.1 reads as booleans and YAML 1.2 as text, with their positions.
Keys, quoted text and explicitly tagged text MUST NOT be reported.

#### Scenario: Key and value

- **WHEN** a document contains `on: no`
- **THEN** only `no` is reported.
