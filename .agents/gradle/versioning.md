# Versioning Specification & CI/CD

## Semantic Versioning

The project follows standard [Semantic Versioning](https://semver.org): `MAJOR.MINOR.PATCH` (e.g., `1.0.0`).

- **MAJOR**: Incompatible API changes.
- **MINOR**: Backwards-compatible new functionality.
- **PATCH**: Backwards-compatible bug fixes.

## Format Architecture

- **CI Builds**:
  ```text
  {MAJOR.MINOR.PATCH}-build.${build number}
  ```

- **Releases**:
  ```text
  {MAJOR.MINOR.PATCH}
  ```

## Workflow

- `project-version` in `gradle.properties` is the single source of truth for the artifact version.
- Do NOT update `project-version` until the project is ready for a release.
- The former `project-iteration` property has been removed; artifact versions no longer carry an iteration suffix, and branches must not bump any iteration counter.
