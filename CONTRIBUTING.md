# Contributing to LogSmith

## Commit messages

This project uses **[Conventional Commits](https://www.conventionalcommits.org)**.
See more examples [here](https://gist.github.com/qoomon/5dfcdf8eec66a051ecd85625518cfd13#examples).

The format a commit is as follows:

```
<type>(<scope>): <description> (#<issue-number>)

<body>
```

**Rules**:

- type: should describe the purpose of the change
- scope (optional): the area affected (e.g. ui, api)
- description: description of the change
- issue-number: number of the issue that the commit is tracking
- body (optional): includes the motivation for the change or any additional contextual information
- Use lowercase
- Don't add a trailing full stop on the first line of the commit
- Use ! after type for breaking changes (see examples below)
- Use the imperative, present tense: "change" not "changed" nor "changes"
    - Think of `this commit will...` or `this commit should`

**Allowed Types**:
| Type | Description |
| - | - |
| **feat** | New feature |
| **fix** | Bug fix |
| **docs** | Documentation |
| **style** | Code formatting / UI styling |
| **refactor** | Code restructure (no behavior change) |
| **perf** | Performance improvement |
| **test** | Tests |
| **build** | Build system / dependencies |
| **ci** | CI/CD pipelines |
| **chore** | Maintenance tasks |
| **revert** | Undoing a previous change |

**Examples:**

```
feat: add new API endpoint (#30)
fix!: resolve JWT refresh token not working (#8)
docs(functional-spec): update functional spec references (#5)
chore(deps): upgrade dependencies (#124)
feat!(api): change ingestion flow (#14)
```

## Issue titles

**Format**:
`<type>(<scope>): <description>`

**Guidelines**:

- Follow the same type and scope conventions as commits
- Use lowercase for the subject
- No trailing full stop
- Use present tense verbs (e.g. add, update, fix)
- Assign the correct label to represent the issue type

**Examples**:

```
feat(api): add new API endpoint
fix(auth): resolve JWT token refresh error
refactor(layout): simplify normalisation structure
docs(functional-spec): convert completed functional spec to PDF
chore(deps): update dependencies
```

### Branch Names

**Format**:

- `<type>/<issue-number>-<description>`
- `<type>/<scope>/<issue-number>-<description>`

**Guidelines**:

- Prefix the description with the related issue number
- Use kebab-case
- Keep names short, clear, and consistent with the issue title

**Examples**:

```
feat/api/30-add-new-endpoint
fix/8-fix-refresh-token
```


### Merge Requests

**Format**:
`<type>(<scope>): <description>`

**Guidelines**:

- Follow the same type and scope conventions as issue titles (without the issue number)


## Example Contribution Workflows

### Scenario 1: Starting work on a new branch

> Issue number 30

1. Create the issue `feat(api): add new api endpoint`
2. Assign the label `feat` to the issue
3. Ensure that main is up to date:
    ```
    git checkout main
    git pull origin main
    ```
4. Create and switch to a new branch: `git checkout -b feat/api/30-add-new-endpoint`
5. Make changes and commit:
    ```
    git add .
    git commit -m "feat(api): add new api endpoint (#30)"
    ```
6. Push the branch changes: `git push -u origin feat/api/30-add-new-endpoint`
7. Create a merge request with the title: `feat(api): add new api endpoint`
8. Once the merge request is approved and merged:
    ```
    git checkout main
    git pull origin main
    git branch -d feat/api/30-add-new-endpoint
    ```

### Scenario 2: Two people working on the same branch

> Branch name: `fix/auth/8-fix-refresh-token`

> Developer A and Developer B are both committing to the same branch.

#### Developer A: pushes changes first to the branch

1. Make changes and commit:
    ```
    git add .
    git commit -m "fix(auth): resolve JWT refresh token not working (#8)"
    ```
2. Push the branch changes: `git push origin fix/auth/8-fix-refresh-token`

#### Developer B: pulls changes before pushing
1. Pull the latest changes from the branch:
    ```
    git checkout fix/auth/8-fix-refresh-token
    git pull origin fix/auth/8-fix-refresh-token

    or

    git checkout fix/auth/8-fix-refresh-token
    git fetch origin
    git merge origin/fix/auth/8-fix-refresh-token
    ```

3. Make changes and commit:
    ```
    git add .
    git commit -m "fix(auth): handle edge case for token refresh (#8)"
    ```
4. Push the branch changes: `git push origin fix/auth/8-fix-refresh-token`

### Scenario 3: Pull latest `main` into your branch (to avoid conflicts before merging)

> You are one `feat/api/30-add-new-endpoint` branch and want to pull the latest `main` changes into your branch.

1. Update local `main` branch:
    ```
    git checkout main
    git pull origin main

    or

    git fetch origin
    git checkout main
    git merge origin/main
    ```
2. Merge `main` into your branch:
    ```
    git checkout feat/api/30-add-new-endpoint
    git merge main
    ```
3. Resolve conflicts if any, then commit any changes and push:
    ```
    git add .
    git commit -m "chore: merge main into feat/api/30-add-new-endpoint (#30)"
    git push origin feat/api/30-add-new-endpoint
    ```

### Scenario 4 : Reverting a commit
> You want to revert a commit that introduced a bug.

1. Identify the commit hash to revert (e.g. `abc1234`)
2. Run the revert command: `git revert abc1234`
3. Edit the commit message if necessary, then save and close the editor.
4. Push the changes to your branch: `git push origin <your-branch-name>`

### Scenario 5: Changing the last commit message
> You want to change the last commit message you made before pushing.

1. Run the amend command: `git commit --amend -m "<new commit message>"`
2. If you have already pushed the commit, force push the changes: `git push --force origin <your-branch-name>`



### Scenario 6: Stash changes from current branch and apply to another branch

> You have uncommitted changes in your current branch and want to switch to another branch without losing those changes.

1. Stash the changes: `git stash`
2. Switch to the target branch: `git checkout <target-branch>`
3. Apply the stashed changes: `git stash pop`
4. Resolve conflicts if any, then continue working.




## Git Hooks

To install the git hooks that this project uses run the following command:

```
./scripts/install-hooks.sh
```

These hooks implement Conventional Commits checks and help enforce structured commit messages
in this project.


**Credits**:

> This contributing guide is adapted from the structure and conventions used in:
> https://gitlab.computing.dcu.ie/hughec73/2026-csc1097-hughec73-monksl5/-/blob/main/CONTRIBUTING.md

