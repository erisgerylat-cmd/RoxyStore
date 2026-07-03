# 🔑 GitHub SSH 配置指南

## 📊 当前状态

✅ **代码已提交**: 本地仓库准备就绪  
✅ **远程仓库已改为 SSH**: git@github.com:erisgerylat-cmd/RoxyStore.git  
⚠️ **SSH 密钥未配置**: 需要生成并添加 SSH 密钥到 GitHub

---

## 🚀 配置步骤

### 步骤 1: 生成 SSH 密钥

打开 Git Bash 或终端，执行：

```bash
ssh-keygen -t ed25519 -C "your_email@example.com"
```

**注意**: 将 `your_email@example.com` 替换为你的 GitHub 注册邮箱

执行过程中会提示：
1. **Enter file in which to save the key**: 直接回车（使用默认路径）
2. **Enter passphrase**: 可以设置密码或直接回车（不设密码）
3. **Enter same passphrase again**: 再次输入密码或回车

---

### 步骤 2: 复制公钥

```bash
# 查看并复制公钥内容
cat ~/.ssh/id_ed25519.pub
```

或者使用 clip 命令直接复制到剪贴板：

```bash
cat ~/.ssh/id_ed25519.pub | clip
```

输出类似于：
```
ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIxxxx... your_email@example.com
```

**完整复制这一行内容**

---

### 步骤 3: 添加到 GitHub

1. 访问 GitHub: https://github.com/settings/keys
2. 点击 **"New SSH key"**
3. 填写信息：
   - **Title**: `RoxyStore Development` (随意命名)
   - **Key type**: `Authentication Key`
   - **Key**: 粘贴刚才复制的公钥内容
4. 点击 **"Add SSH key"**

---

### 步骤 4: 测试 SSH 连接

```bash
ssh -T git@github.com
```

首次连接会提示：
```
The authenticity of host 'github.com (IP)' can't be established.
ED25519 key fingerprint is SHA256:xxx...
Are you sure you want to continue connecting (yes/no/[fingerprint])?
```

输入 `yes` 并回车

如果配置成功，会显示：
```
Hi erisgerylat-cmd! You've successfully authenticated, but GitHub does not provide shell access.
```

---

### 步骤 5: 推送代码

```bash
git push -u origin master
```

---

## 🎯 快速操作流程

```bash
# 1. 生成 SSH 密钥 (替换邮箱地址)
ssh-keygen -t ed25519 -C "your_email@example.com"

# 2. 复制公钥到剪贴板
cat ~/.ssh/id_ed25519.pub | clip

# 3. 访问 GitHub 添加 SSH Key
# https://github.com/settings/keys

# 4. 测试连接
ssh -T git@github.com

# 5. 推送代码
git push -u origin master
```

---

## 🔧 替代方案

如果 SSH 配置太麻烦，你也可以：

### 方案 A: 使用 GitHub Desktop (推荐)

1. 下载安装: https://desktop.github.com/
2. 登录 GitHub 账号
3. 添加本地仓库: `File` > `Add local repository` > 选择 `D:\Programing\RoxyStore`
4. 点击 `Publish repository` 或 `Push origin`

**优点**: 
- 无需配置 SSH
- 图形界面简单易用
- 自动处理认证

### 方案 B: 使用 Personal Access Token (经典方式)

1. 生成 Token: https://github.com/settings/tokens
   - 点击 `Generate new token (classic)`
   - 勾选 `repo` 权限
   - 生成并复制 Token

2. 切换回 HTTPS 并使用 Token:
```bash
# 切换回 HTTPS
git remote remove origin
git remote add origin https://github.com/erisgerylat-cmd/RoxyStore.git

# 推送时会提示输入用户名和密码
# 用户名: erisgerylat-cmd
# 密码: 粘贴刚才生成的 Token
git push -u origin master
```

3. 保存凭据（可选）:
```bash
git config --global credential.helper store
```

---

## 📝 常见问题

### Q1: 生成密钥时提示 "ed25519 not supported"

**A**: 使用 RSA 算法：
```bash
ssh-keygen -t rsa -b 4096 -C "your_email@example.com"
```

然后复制 `~/.ssh/id_rsa.pub` 的内容

### Q2: 找不到公钥文件

**A**: 检查密钥是否生成成功：
```bash
ls ~/.ssh/
```

应该看到 `id_ed25519` 和 `id_ed25519.pub` 文件

### Q3: 推送时还是提示 Permission denied

**A**: 
1. 确认已将公钥添加到 GitHub
2. 测试连接: `ssh -T git@github.com`
3. 检查远程仓库地址: `git remote -v`

### Q4: 推送时提示 "repository not found"

**A**: 
1. 确认仓库名称正确: `erisgerylat-cmd/RoxyStore`
2. 确认仓库已在 GitHub 上创建
3. 确认你有该仓库的写权限

---

## ✅ 成功标志

推送成功后会显示类似信息：

```
Enumerating objects: 83, done.
Counting objects: 100% (83/83), done.
Delta compression using up to 8 threads
Compressing objects: 100% (75/75), done.
Writing objects: 100% (83/83), 150.23 KiB | 5.01 MiB/s, done.
Total 83 (delta 5), reused 0 (delta 0), pack-reused 0
remote: Resolving deltas: 100% (5/5), done.
To github.com:erisgerylat-cmd/RoxyStore.git
 * [new branch]      master -> master
branch 'master' set up to track 'origin/master'.
```

访问仓库地址验证: https://github.com/erisgerylat-cmd/RoxyStore

---

## 🎉 推送成功后

你将在 GitHub 上看到：

- ✅ 83 个文件
- ✅ 15,077 行代码
- ✅ 完整的项目文档
- ✅ 清晰的提交历史
- ✅ README.md 作为项目首页

---

**建议**: 使用 **GitHub Desktop** 最简单，或按照上述步骤配置 SSH 密钥。

配置完成后，运行 `git push -u origin master` 即可推送！🚀
