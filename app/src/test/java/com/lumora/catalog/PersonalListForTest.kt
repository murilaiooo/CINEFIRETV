package com.lumora.catalog

import java.io.File
import org.junit.Assume.assumeTrue

/** The owner's list lives outside Git. Without it, the tests that read it are skipped. */
internal fun personalListForTest(name: String): File =
    File("../private/backup-listas/$name").also { assumeTrue("personal list not present", it.isFile) }
