package dev.yuyuyuyuyu.claudeghadmissionhook.spec

const val REPOSITORY_ON_A_NON_DEFAULT_BRANCH = """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
echo a > a
git add a
git -c user.name=x -c user.email=x@example.com commit --quiet -m a
"""
