#!/bin/bash

echo "=========================================="
echo "🚀 推送到 GitHub"
echo "=========================================="
echo ""

# 检查是否已配置远程仓库
if git remote get-url origin &>/dev/null; then
    echo "✅ 远程仓库已配置: $(git remote get-url origin)"
    echo ""
    read -p "是否使用现有远程仓库? (y/n): " use_existing
    if [ "$use_existing" != "y" ] && [ "$use_existing" != "Y" ]; then
        git remote remove origin
    fi
fi

# 如果没有远程仓库，提示用户输入
if ! git remote get-url origin &>/dev/null; then
    echo "请输入 GitHub 仓库信息："
    echo ""
    read -p "GitHub 用户名: " github_username
    read -p "仓库名称 (默认: tts): " repo_name
    repo_name=${repo_name:-tts}
    
    echo ""
    echo "选择连接方式："
    echo "1) HTTPS (需要 Personal Access Token)"
    echo "2) SSH (需要配置 SSH key)"
    read -p "请选择 (1/2): " connection_type
    
    if [ "$connection_type" = "1" ]; then
        remote_url="https://github.com/${github_username}/${repo_name}.git"
    else
        remote_url="git@github.com:${github_username}/${repo_name}.git"
    fi
    
    echo ""
    echo "添加远程仓库: $remote_url"
    git remote add origin "$remote_url"
fi

# 检查当前分支
current_branch=$(git branch --show-current)
if [ "$current_branch" != "main" ] && [ "$current_branch" != "master" ]; then
    echo ""
    echo "当前分支: $current_branch"
    read -p "是否重命名为 main? (y/n): " rename_branch
    if [ "$rename_branch" = "y" ] || [ "$rename_branch" = "Y" ]; then
        git branch -M main
        current_branch="main"
    fi
fi

# 推送代码
echo ""
echo "=========================================="
echo "📤 推送代码到 GitHub..."
echo "=========================================="
echo ""

# 检查是否有未提交的更改
if [ -n "$(git status --porcelain)" ]; then
    echo "⚠️  发现未提交的更改"
    git status --short
    echo ""
    read -p "是否先提交这些更改? (y/n): " commit_changes
    if [ "$commit_changes" = "y" ] || [ "$commit_changes" = "Y" ]; then
        read -p "提交信息: " commit_message
        commit_message=${commit_message:-"Update files"}
        git add .
        git commit -m "$commit_message"
    fi
fi

# 推送
echo ""
echo "正在推送到 GitHub..."
git push -u origin "$current_branch"

if [ $? -eq 0 ]; then
    echo ""
    echo "=========================================="
    echo "✅ 推送成功！"
    echo "=========================================="
    echo ""
    remote_url=$(git remote get-url origin)
    if [[ "$remote_url" == *"github.com"* ]]; then
        # 提取仓库 URL
        if [[ "$remote_url" == *"git@"* ]]; then
            # SSH URL: git@github.com:user/repo.git
            repo_url=$(echo "$remote_url" | sed 's/git@github.com:/https:\/\/github.com\//' | sed 's/\.git$//')
        else
            # HTTPS URL: https://github.com/user/repo.git
            repo_url=$(echo "$remote_url" | sed 's/\.git$//')
        fi
        echo "🌐 访问你的仓库:"
        echo "   $repo_url"
    fi
else
    echo ""
    echo "=========================================="
    echo "❌ 推送失败"
    echo "=========================================="
    echo ""
    echo "可能的原因："
    echo "1. GitHub 仓库不存在，请先创建："
    echo "   https://github.com/new"
    echo ""
    echo "2. 认证失败，请检查："
    echo "   - HTTPS: 使用 Personal Access Token"
    echo "   - SSH: 确保 SSH key 已添加到 GitHub"
    echo ""
    echo "3. 权限不足，确保有推送权限"
fi
