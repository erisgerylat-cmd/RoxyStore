#!/bin/bash

echo "======================================"
echo "RoxyCode 角色商城 - 项目初始化脚本"
echo "======================================"
echo ""

# 检查必要工具
echo "检查环境依赖..."

check_command() {
    if ! command -v $1 &> /dev/null; then
        echo "❌ $1 未安装"
        return 1
    else
        echo "✅ $1 已安装"
        return 0
    fi
}

check_command java
check_command node
check_command npm
check_command docker
check_command mvn

echo ""
echo "======================================"
echo "创建项目目录结构..."
echo "======================================"

# 创建后端目录
mkdir -p backend/src/main/java/com/roxy/store/{common,config,auth,user,rolepkg,scan,storage,audit,search,preview}
mkdir -p backend/src/main/resources/{db/migration,schemas,static,templates}
mkdir -p backend/src/test/java/com/roxy/store

# 创建前端目录
mkdir -p frontend/src/{api,components,views,stores,router,types,assets}
mkdir -p frontend/public

# 创建契约目录
mkdir -p contracts/{schemas,openapi,examples}

# 创建基础设施目录
mkdir -p infra/{docker,nginx,minio,mysql}

# 创建文档目录
mkdir -p docs/{api,architecture,implementation/modules,deployment}

echo "✅ 目录结构创建完成"
echo ""

echo "======================================"
echo "下一步操作:"
echo "======================================"
echo ""
echo "1. 创建后端 pom.xml (参考 docs/implementation/01-phase0-initialization.md)"
echo "2. 创建前端 package.json (参考同一文档)"
echo "3. 启动基础设施: cd infra && docker-compose up -d"
echo "4. 启动后端: cd backend && mvn spring-boot:run"
echo "5. 启动前端: cd frontend && npm install && npm run dev"
echo ""
echo "详细指南请查看: IMPLEMENTATION_GUIDE.md"
echo ""
echo "🚀 准备开始构建 RoxyCode 角色商城吧！"

