package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class PullRequestCreateTest {
    private val sandbox = Sandbox().also { it.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES) }

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should ask when the draft flag is given in its short form`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr create -R github.com/owner/repo """ +
                        """-d --title x"}}""",
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when the body comes from a quoted command substitution`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr create -R github.com/owner/repo """ +
                        """--draft --title x --body \"${'$'}(cat body.md)\""}}""",
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when the creation is hidden in a nested shell`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"bash -c \"gh pr create -R """ +
                        """github.com/owner/repo --draft --title x\""}}""",
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when the repository is named before the subcommand`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh -R github.com/owner/repo pr create """ +
                        """--draft --title x"}}""",
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when a redirection follows the command`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr create -R github.com/owner/repo """ +
                        """--draft --title x 2>&1"}}""",
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should deny when the repository is owned by another user like the one a fork was made from`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_WHERE_ANOTHER_USER_OWNS_THE_REPOSITORY)

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr create -R github.com/owner/repo """ +
                        """--draft --title x"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "github.com/owner/repo is owned by owner, not by user, whom gh is signed in as on github.com. " +
                    "`gh pr create` is only allowed in a repository the user owns.",
        )
    }

    @Test
    fun `should deny when the repository is not named`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr create --draft --title x"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny when the repository is named without its host`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr create -R owner/repo --draft """ +
                        """--title x"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other = "If the repository is on github.com, that is -R github.com/owner/repo.",
        )
    }

    @Test
    fun `should deny rather than wait when GitHub does not answer`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_THAT_DOES_NOT_ANSWER)

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr create -R github.com/owner/repo """ +
                        """--draft --title x"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny when the draft flag is switched off`() {
        // Arrange

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr create --draft=false --title x"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny when --draft is only the value of another flag`() {
        // Arrange

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr create --title --draft"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny when --draft is only part of a comment`() {
        // Arrange

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr create --title x # --draft"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny when an unquoted expansion could turn into further flags`() {
        // Arrange

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr create --draft --title x """ +
                        """${'$'}EXTRA"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny when a flag after a redirection turns --draft off`() {
        // Arrange

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr create --draft --title x > """ +
                        """/dev/null --draft=false"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`gh pr create` would open a pull request that is ready for review, because --draft is not in " +
                    "effect. Only a draft pull request may be created: pass --draft, and leave marking it as ready " +
                    "to the user.",
        )
    }

    @Test
    fun `should deny when a flag ahead of the subcommand takes another subcommand for its value`() {
        // Arrange

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr --title view create --body x"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`gh pr create` is put to the user only when this hook can read every argument of it, and here " +
                    "it cannot: --title comes before `pr create`, where gh may take the word after it for its value. " +
                    "Put it after `pr create`.",
        )
    }

    @Test
    fun `should deny when xargs could add flags unseen`() {
        // Arrange

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"echo --draft=false | xargs gh pr """ +
                        """create -R github.com/owner/repo --draft --title x"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "This gh command is run through xargs or parallel, which adds arguments that this hook cannot " +
                    "see, and they could turn it into a write. Give gh all of its arguments on the command line " +
                    "itself.",
        )
    }

    @Test
    fun `should deny a flag GitHub has not shipped yet`() {
        // Arrange

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"gh pr create --draft """ +
                        """--some-future-flag x"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny when the repository is named by an expansion`() {
        // Arrange
        sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)
        sandbox.environment(name = "REPO", value = "github.com/owner/repo")
        val payload =
            bashPayload(command = """gh pr create -R "\${'$'}REPO" --draft --title x""")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }
}
