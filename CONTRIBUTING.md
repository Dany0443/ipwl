# Contributing to IPWL

Thank you for contributing to IPWL! To keep the repository organized and ensure seamless automated builds and releases, please follow these guidelines.

## Branching Model

IPWL uses a **multi-version branching strategy**:

- **`main`**: The primary development branch defaults to the latest release target (**26.4**).
- **`26.4.1`** remains available for manual builds.
- **`26.4`**, **`26.3`**, **`26.2`**, **`26.1`**: Dedicated branches for 26.x versions (Maintained).
- **`1.21.1`** through **`1.21.11`**: Legacy branches. IPWL 1.5.6 includes backports for 1.21.1, 1.21.7, 1.21.9 and 1.21.11.

### Submitting Pull Requests
- New features and active enhancements should be submitted against **`main`**.
- Fixes or backports specific to an older Minecraft version should target that version's dedicated branch (e.g. `1.21.1`).
- All code for the mod is located directly at the root of each branch (`src/`, `build.gradle`, etc.).

## Commit Message Convention

We follow the [Conventional Commits](https://www.conventionalcommits.org/) specification. All commit messages and pull request titles should use the format:

```text
<type>(<optional scope>): <description>
```

### Common Types

| Prefix | Description | Example |
|---|---|---|
| `feat:` | A new feature or capability | `feat(whitelist): add subnet CIDR matching support` |
| `fix:` | A bug fix | `fix(auth): fix race condition during disconnect handling` |
| `security:` | Security hardening, vulnerability fix, or bot protection | `security(ratelimit): enforce tempban on rapid credential stuffing` |
| `chore:` | Build system changes, dependency updates, maintenance | `chore(gradle): upgrade Fabric Loom to 1.20.2` |
| `docs:` | Documentation improvements | `docs(readme): add branch structure guide` |
| `refactor:` | Code change that neither fixes a bug nor adds a feature | `refactor(manager): extract connection state logic` |
| `perf:` | A code change that improves performance | `perf(cache): optimize IP lookup lookup time` |
| `ci:` | Changes to CI/CD workflows and scripts | `ci(release): add automated draft release workflow` |
| `test:` | Adding or modifying tests | `test(ip): add unit tests for IPv6 parsing` |

## Local Development and Testing

1. Ensure you have **Java 25** installed.
2. Clone the repository and switch to your desired version branch:
   ```bash
   git checkout <branch-name>
   ```
3. Build the mod using the Gradle wrapper:
   ```bash
   ./gradlew build
   ```
4. Find the compiled jars in `build/libs/`.

On `main`, `26.4.1` and `26.4`, you can test both targets without switching branches.

```bash
./gradlew build -Pminecraft_version=26.4
./gradlew build -Pminecraft_version=26.4.1
```

The selected Minecraft version sets the Fabric API dependency, the jar name and the Minecraft requirement in `fabric.mod.json`. Keep the matching `fabric_api_version.<version>` entry in `gradle.properties` when updating a target. The build runs Fabric Loader JUnit tests in the server environment.

## Automated CI and Releases

- **Continuous Integration (`build.yml`)**: Compiles the jar file automatically on every push and pull request across all branches. Jars are uploaded as GitHub Actions artifacts.
- **Draft Releases (`release-draft.yml`)**: Builds 1.21.1, 1.21.7, 1.21.9, 1.21.11, 26.1, 26.2, 26.3 and 26.4 from their version branches. Each jar must match the release version in both its filename and `fabric.mod.json`. Select `build_only` when running manually to upload just the workflow artifacts without creating a tag or draft.
