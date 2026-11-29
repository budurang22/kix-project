#!/usr/bin/env python3
"""guard.py 회귀·권한 테스트. 실행: python3 -I .claude/hooks/test_guard.py

임시 폴더에 가짜 저장소(main)와 worktree(wt-fe), 무관한 저장소(other)를 만들어 검사한다.
실제 프로젝트 파일은 건드리지 않는다. exit code 2 = 차단, 0 = 허용.
"""
import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest

GUARD = os.path.join(os.path.dirname(os.path.abspath(__file__)), "guard.py")
GIT = ["git", "-c", "user.name=t", "-c", "user.email=t@t"]


def git(cwd, *args):
    subprocess.run(GIT + list(args), cwd=cwd, check=True, capture_output=True)


class GuardTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.base = os.path.realpath(tempfile.mkdtemp(prefix="kix-guard-"))
        b = cls.base
        cls.main, cls.wt, cls.other, cls.scratch = (os.path.join(b, d) for d in ("main", "wt-fe", "other", "scratch"))
        for d in ("backend/src", "frontend/src", "infra", ".github/workflows", "docs", ".claude/rules", "design/tokens"):
            os.makedirs(os.path.join(cls.main, d))
        os.makedirs(cls.other)
        os.makedirs(cls.scratch)
        for f in ("CLAUDE.md", "README.md", "backend/src/A.java", "frontend/src/App.jsx", "docs/a.md"):
            open(os.path.join(cls.main, f), "w").close()
        git(cls.main, "init", "-q", "-b", "main")
        git(cls.main, "add", "-A")
        git(cls.main, "commit", "-q", "-m", "init")
        git(cls.main, "worktree", "add", "-q", "-b", "feature/frontend-x", cls.wt)
        git(cls.other, "init", "-q")
        os.symlink("../backend", os.path.join(cls.main, "docs", "link-be"))
        os.symlink("../frontend", os.path.join(cls.main, "docs", "link-fe"))
        os.symlink(os.path.join(cls.main, "frontend"), os.path.join(cls.scratch, "lnk"))

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.base, ignore_errors=True)

    def run_guard(self, tool, tool_input, cwd=None):
        cwd = cwd or self.main
        env = dict(os.environ, CLAUDE_PROJECT_DIR=self.main)
        data = {"tool_name": tool, "tool_input": tool_input, "cwd": cwd}
        r = subprocess.run([sys.executable, "-I", GUARD], input=json.dumps(data), text=True, env=env, capture_output=True)
        return r.returncode, r.stderr

    def ok(self, cmd, cwd=None):
        code, err = self.run_guard("Bash", {"command": cmd.replace("$MAIN", self.main).replace("$WT", self.wt)}, cwd)
        self.assertEqual(code, 0, "허용되어야 함: %r\n%s" % (cmd, err))

    def no(self, cmd, cwd=None):
        code, err = self.run_guard("Bash", {"command": cmd.replace("$MAIN", self.main).replace("$WT", self.wt)}, cwd)
        self.assertEqual(code, 2, "차단되어야 함: %r\n%s" % (cmd, err))

    def edit_ok(self, path, cwd=None):
        code, err = self.run_guard("Edit", {"file_path": path}, cwd)
        self.assertEqual(code, 0, "허용되어야 함: %s\n%s" % (path, err))

    def edit_no(self, path, cwd=None):
        code, err = self.run_guard("Edit", {"file_path": path}, cwd)
        self.assertEqual(code, 2, "차단되어야 함: %s\n%s" % (path, err))
        return err

    # ---- 회귀: 기존 정책 (Edit)
    def test_edit_allowed(self):
        for p in ("CLAUDE.md", "design/approved.md", "docs/progress.md", ".claude/rules/x.md",
                  "backend/src/A.java", "backend/src/B.java", "backend/build.gradle",
                  "infra/docker-compose.yml", "infra/Dockerfile", ".github/workflows/ci.yml", ".env.example"):
            self.edit_ok(os.path.join(self.main, p))

    def test_edit_blocked(self):
        for p in ("frontend/src/App.jsx", "frontend/Dockerfile", ".gitignore", ".env", ".env.local",
                  "README.md", "design/tokens/tokens.json", ".git/config"):
            self.edit_no(os.path.join(self.main, p))

    def test_edit_outside_repos_allowed(self):
        self.edit_ok(os.path.join(self.scratch, "memo.txt"))
        self.edit_ok(os.path.join(self.other, "x.java"))  # 무관한 저장소

    # ---- 회귀: 기존 정책 (Bash)
    def test_bash_allowed(self):
        for c in ("git status -sb", "git diff --stat", "git log --oneline -5", "git --no-pager branch -vv",
                  "git check-ignore .env", "git -C $WT status", "ls frontend", "cat docs/a.md",
                  "cat frontend/src/App.jsx", "cat $WT/frontend/src/App.jsx", "grep -rn foo backend/",
                  "sed -n 1,5p backend/src/A.java", "./gradlew --version", "docker --version", "docker ps",
                  "./gradlew test --tests '*OrderServiceTest'", "./gradlew cleanTest test", "git worktree list",
                  "git branch --list 'feature/order*'", "git rev-list --left-right --count develop...feature/order",
                  "git merge-base develop feature/order", "echo x > backend/Foo.java", "touch backend/Foo.java",
                  "mkdir backend/x", "cd backend && touch Foo.java",
                  "docker compose ps", "docker build -t kix-backend ./backend", "docker compose -f infra/docker-compose.yml config",
                  "docker compose -f infra/docker-compose.yml build", "docker compose -p kix-verify up -d --build",
                  "docker compose -p kix-verify down", "docker compose --project-name kix-verify-2 stop",
                  "docker exec kix-mysql sh -c 'echo hi'", "docker exec -i -e A=b kix-mysql mysql --version",
                  "docker compose logs --tail 50", "npm --version", "npm ls", "python3 --version", "echo hi",
                  "echo x > docs/a.md", "git diff backend/ > /dev/null 2>&1",
                  "cat > docs/n.md <<'EOF'\nbackend cp rm touch\nEOF"):
            self.ok(c)

    def test_bash_blocked(self):
        for c in ("git add .", "git commit -m x", "git push", "git checkout -b x", "git branch newbranch",
                  "git branch -D x", "git remote add o u", "git config user.name x", "git worktree add ../x",
                  "git merge develop", "git reset --hard", "git clean -fd", "git push --force", "git worktree remove x",
                  "git branch feature/x", "npm install", "npx vite", "docker run x", "docker compose up",
                  "docker compose down", "docker compose -p kix-verify down -v", "docker compose -p kix-verify down --volumes",
                  "docker compose -p kix-verify down --rmi all", "docker compose -p prod up", "docker compose rm",
                  "docker exec other sh", "docker exec mysql sh", "docker rm kix-mysql", "docker volume rm x",
                  "docker system prune", "docker push x", "docker build --push .", "docker login", "docker stop kix-mysql",
                  "aws s3 ls", "gh pr create", "ssh host", "brew install x"):
            self.no(c)

    def test_bash_source_mutation_blocked(self):
        for c in ("echo x > frontend/Foo.java", "touch frontend/a.js", "mkdir frontend/x", "rm -rf frontend/src",
                  "cp docs/a.md frontend/", "sed -i s/a/b/ frontend/src/App.jsx", "echo x | tee frontend/x",
                  "mv docs/a.md frontend/", "python3 -c \"open('backend/x','w')\"", "ln -s x frontend/l",
                  "echo x > .env", "cp docs/a.md .env"):
            self.no(c)

    # ---- 신규: cd / 상대·절대 경로 우회
    def test_cd_bypass_blocked(self):
        for c in ("cd frontend && echo x > Foo.java", "cd frontend; touch a.js", "cd frontend\ntouch Foo.java",
                  "(cd frontend && touch Foo)", "cd docs && echo x > ../frontend/F", "pushd frontend && touch F",
                  "cd docs/.. && touch frontend/F", "cd .git && touch F"):
            self.no(c)

    def test_cd_allowed(self):
        self.ok("cd docs && touch x.md")
        self.ok("(cd backend && ls); touch docs/x.md")  # 서브셸 종료 후 작업 디렉터리 복원

    def test_path_forms_blocked(self):
        self.no("echo x > $MAIN/frontend/F")
        self.no("echo x > docs/../frontend/F")
        self.ok("echo x > $MAIN/infra/F")
        self.ok("echo x > docs/../backend/F")
        self.no("echo x > ./frontend/F")
        self.ok("echo x > ../main/backend/F", cwd=self.scratch)
        self.no("echo x > ../main/frontend/F", cwd=self.scratch)

    def test_wrappers_and_expansion_blocked(self):
        for c in ("env X=1 rm -rf frontend", "bash -c 'touch frontend/F'", 'sh -c "cd frontend && touch x"',
                  'eval "touch frontend/F"', "ls frontend | xargs rm", "find frontend -delete",
                  "find . -name x -exec rm {} \\;", "rm -rf ..", "rm -rf .", "rm -rf ./*",
                  "echo $(touch frontend/F)", "echo `touch frontend/F`", "touch $UNDEFINED_KIX/x",
                  "touch {frontend,docs}/x", "tar -xzf a.tgz -C frontend", "curl -o frontend/x http://e"):
            self.no(c)

    def test_symlink_bypass_blocked(self):
        self.edit_ok(os.path.join(self.main, "docs/link-be/F"))  # backend는 허용
        self.edit_no(os.path.join(self.main, "docs/link-fe/F"))
        self.edit_no(os.path.join(self.scratch, "lnk/F"))
        self.ok("echo x > docs/link-be/F")
        self.no("touch docs/link-fe/F")
        self.no("echo x > lnk/F", cwd=self.scratch)

    # ---- 신규: 다른 worktree에도 동일 제한 (Codex worktree 보호가 아니라 Claude Code 제한)
    def test_worktree_edit(self):
        for p in ("frontend/src/App.jsx", "frontend/Dockerfile", ".env"):
            self.edit_no(os.path.join(self.wt, p))
        for p in ("docs/x.md", ".claude/x.md", "CLAUDE.md", "backend/src/A.java", "infra/x.yml", ".github/workflows/x.yml"):
            self.edit_ok(os.path.join(self.wt, p))

    def test_worktree_bash(self):
        self.no("echo x > ../wt-fe/frontend/a")
        self.ok("echo x > $WT/infra/a")
        self.no("echo x > $WT/frontend/a")
        self.ok("echo x > $WT/backend/a")
        self.no("cd ../wt-fe/frontend && touch a")
        self.no("rm -rf ../wt-fe")
        self.no("echo x > frontend/a", cwd=self.wt)
        self.ok("echo x > docs/a.md", cwd=self.wt)

    # ---- 구현 모드: 커밋·push·PR 허용, 병합·force·보호 브랜치 차단 (DEC-033)
    def test_git_publish_allowed_on_feature_branch(self):
        for c in ("git add backend/src/A.java docs/a.md", "git add backend docs", "git add CLAUDE.md", "git add infra .github .env.example",
                  "git commit -m 'feat(order): x'", "git commit -m \"feat: a\n\n- b\"",
                  "git push", "git push -u origin feature/frontend-x", "git push origin HEAD",
                  "gh pr create --base develop --title t --body b", "gh pr view 1", "gh pr list", "gh pr checks 1"):
            self.ok(c, cwd=self.wt)
        self.ok("git -C $WT commit -m x")

    def test_git_publish_blocked(self):
        # 보호 브랜치(main)에서는 커밋·push 불가
        for c in ("git commit -m x", "git push", "git push origin HEAD", "git push -u origin feature/frontend-x"):
            self.no(c)
        # 어느 브랜치에서든 막는 것
        for c in ("git add .", "git add -A", "git add", "git add -u", "git add frontend/src/App.jsx", "git add .env",
                  "git add frontend", "git add .env.local", "git commit --amend -m x", "git commit -am x", "git commit -a -m x",
                  "git commit --no-verify -m x", "git push --force", "git push -f origin feature/x",
                  "git push --force-with-lease", "git push origin +feature/x", "git push origin main",
                  "git push origin develop", "git push origin HEAD:main", "git push origin :feature/x",
                  "git push --delete origin feature/x", "git push --all", "git merge develop", "git rebase develop",
                  "git reset --hard", "git clean -fd", "git stash", "git checkout main", "git switch main",
                  "gh pr create --base main --title t", "gh pr create --title t", "gh pr merge 1", "gh pr close 1",
                  "gh api repos/x/y", "gh repo delete x"):
            self.no(c, cwd=self.wt)

    def test_frontend_message_names_codex(self):
        err = self.edit_no(os.path.join(self.main, "frontend/src/App.jsx"))
        self.assertIn("Codex", err)


if __name__ == "__main__":
    unittest.main(verbosity=2)
