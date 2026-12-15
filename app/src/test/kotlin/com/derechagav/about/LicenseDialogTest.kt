package com.derechagav.about

import org.junit.Assert.assertEquals
import org.junit.Test

class LicenseDialogTest {

    @Test
    fun `joins the lines of each paragraph, so the text wraps to the phone`() {
        val text = "Copyright (c) 2021\n\n  Redistribution and use in source\n  and binary forms\n\nTHIS SOFTWARE"

        assertEquals("Copyright (c) 2021\n\nRedistribution and use in source and binary forms\n\nTHIS SOFTWARE", text.unwrapped())
    }
}
