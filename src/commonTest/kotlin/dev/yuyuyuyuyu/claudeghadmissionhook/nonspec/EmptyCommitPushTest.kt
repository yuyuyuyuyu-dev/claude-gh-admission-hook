package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EmptyCommitPushTest {
    private val sandbox = Sandbox().also { it.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES) }

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should deny a push whose newest commit is empty`() {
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
echo a > a
git add a
git -c user.name=x -c user.email=x@example.com commit --quiet -m a
git -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m empty
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push -u origin """ +
                        """refs/heads/feature/x"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other = "`git push` would send an empty commit, one that changes no file:",
        )
    }

    @Test
    fun `should deny a push with an empty commit under a commit that changes a file`() {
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
git -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m empty
echo a > a
git add a
git -c user.name=x -c user.email=x@example.com commit --quiet -m a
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
    fun `should deny a push that names nothing when it would send an empty commit`() {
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
git config branch.feature/x.remote origin
git config branch.feature/x.merge refs/heads/feature/x
git -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m empty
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
    fun `should deny a push that sends an empty commit from a subdirectory of the work tree`() {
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
mkdir d
echo a > d/a
git add d
git -c user.name=x -c user.email=x@example.com commit --quiet -m a
git -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m empty
echo b > b
git add b
git -c user.name=x -c user.email=x@example.com commit --quiet -m b
cd d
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
    fun `should deny a push in a command that also makes a commit`() {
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
                    """{"tool_name":"Bash","tool_input":{"command":"git commit --allow-empty -m x && git """ +
                        """push origin HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`git push` is let through only after this hook has looked at the commits it would send, and " +
                    "this command also may add commits to a branch with `git commit`, so those commits are not there " +
                    "yet when this hook looks. Run `git push` in a call of its own.",
        )
    }

    @Test
    fun `should deny a push in a command that also moves a branch with git reset`() {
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
                    """{"tool_name":"Bash","tool_input":{"command":"git reset --hard HEAD && git push """ +
                        """origin HEAD"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push when the commit to send cannot be found`() {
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
                    """{"tool_name":"Bash","tool_input":{"command":"git push origin """ +
                        """refs/heads/feature/y:refs/heads/feature/y"}}""",
                directory = work,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`git push` is let through only after this hook has made sure that it sends no empty commit, and " +
                    "that could not be done",
        )
    }

    @Test
    fun `should let a push through when every commit it sends changes a file`() {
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
echo a > a
git add a
git -c user.name=x -c user.email=x@example.com commit --quiet -m a
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push -u origin """ +
                        """refs/heads/feature/x"}}""",
                directory = work,
            )

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should let a push through when its empty commit is already on the remote`() {
        // Arrange
        val work =
            sandbox.arrange(
                script =
                    """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m empty
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
echo a > a
git add a
git -c user.name=x -c user.email=x@example.com commit --quiet -m a
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push -u origin """ +
                        """refs/heads/feature/x"}}""",
                directory = work,
            )

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should let a push through when it sends a merge commit`() {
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
git switch --quiet -c feature/y
echo b > b
git add b
git -c user.name=x -c user.email=x@example.com commit --quiet -m b
git switch --quiet -c feature/x main
echo a > a
git add a
git -c user.name=x -c user.email=x@example.com commit --quiet -m a
git -c user.name=x -c user.email=x@example.com merge --quiet --no-edit feature/y
""",
            )

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push -u origin """ +
                        """refs/heads/feature/x"}}""",
                directory = work,
            )

        // Assert
        assertNull(actual = outcome.decision)
    }
}
