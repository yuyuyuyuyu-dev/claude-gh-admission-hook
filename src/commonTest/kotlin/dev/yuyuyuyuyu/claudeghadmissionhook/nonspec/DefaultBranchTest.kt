package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class DefaultBranchTest {
    private val sandbox = Sandbox().also { it.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES) }

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should deny pushing the default branch while it is checked out`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push -u origin HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`git push` would push to main, which is the default branch of origin. Only a non-default branch " +
                    "may be pushed: create one with `git switch -c NON-DEFAULT-BRANCH`, and push it with `git push " +
                    "-u origin refs/heads/NON-DEFAULT-BRANCH`.",
        )
    }

    @Test
    fun `should deny a push that names nothing while the default branch is checked out`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git config branch.main.remote origin
git config branch.main.merge refs/heads/main
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny pushing the default branch by its full name from another branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin refs/heads/main"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny pushing another branch to the default branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin HEAD:refs/heads/main"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push that names nothing when its upstream is the default branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
git config push.default upstream
git config branch.feature/x.remote origin
git config branch.feature/x.merge refs/heads/main
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push that the git configuration maps to the default branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
git config remote.origin.push 'refs/heads/feature/x:refs/heads/main'
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push that the git configuration makes push every branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
git config remote.origin.push 'refs/heads/*:refs/heads/*'
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push that names nothing when the push default setting pushes every matching branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
git config push.default matching
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny pushing every branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push --all origin"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny pushing HEAD while it is detached`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet --detach
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`git push` would push the branch that is checked out, but HEAD is detached, so which branch it " +
                    "would push to cannot be determined.",
        )
    }

    @Test
    fun `should deny a push when the default branch of the remote cannot be looked up`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push nowhere HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`git push` is let through only after this hook has made sure that it does not push to the " +
                    "default branch, and that could not be done",
        )
    }

    @Test
    fun `should deny a push in a command that also switches the branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git switch main && git push origin """ +
                        """HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`git push` and git commands that may be aliases are let through only after this hook has looked " +
                    "at the git configuration they would run under and the branch that is checked out, and this " +
                    "command also may switch the branch that is checked out with `git switch`, so either could be " +
                    "another one by the time they run.",
        )
    }

    @Test
    fun `should deny a push in a command that also checks out a branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git checkout main && git push origin """ +
                        """HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push in a command that also renames the branch`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git branch -m main && git push origin """ +
                        """HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push in a command that also checks out a pull request`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr checkout 5 && git push origin """ +
                        """HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }
}
