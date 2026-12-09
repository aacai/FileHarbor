# 项目约定

## Git 历史与分支

- **禁止创建任何 backup / 备份分支**（如 `backup/*`、`*-backup` 等）。历史改写、压缩 commit 时不再保留备份分支，直接改写。
- 压缩、rebase、改写 commit 历史无需事先征求同意，直接执行；本仓库由用户一人维护。
- 远端只保留 `master` 分支，其余分支合并后即可删除。
- `git push --force-with-lease origin master` 由用户自行执行，除非用户明确要求代为执行。
