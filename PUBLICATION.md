# Как быстро опубликовать проект в публичный GitHub

## Вариант 1 — через GitHub CLI

```bash
gh auth login
git init
git add .
git commit -m "Initial commit"
gh repo create YOUR_NAME/kv-grpc-tarantool --public --source=. --remote=origin --push
```

## Вариант 2 — вручную

```bash
git init
git add .
git commit -m "Initial commit"
git branch -M main
git remote add origin git@github.com:YOUR_NAME/kv-grpc-tarantool.git
git push -u origin main
```
