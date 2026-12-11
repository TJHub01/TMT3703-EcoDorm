package com.ecodorm.app

import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReportUploadFailureTest {
    @Test
    fun connectionAndUnknownFailuresKeepTheReportRetryable() {
        assertEquals(ReportUploadFailure.CONNECTION, failure(Code.UNAVAILABLE))
        assertEquals(ReportUploadFailure.CONNECTION, failure(Code.DEADLINE_EXCEEDED))
        assertFalse(failure(Code.ABORTED).rejected)
        assertFalse(ReportUploadFailure.from(IllegalStateException()).rejected)
    }

    @Test
    fun accessAndInvalidDataFailuresAreRejected() {
        assertEquals(ReportUploadFailure.ACCESS, failure(Code.PERMISSION_DENIED))
        assertEquals(ReportUploadFailure.ACCESS, failure(Code.UNAUTHENTICATED))
        assertEquals(ReportUploadFailure.INVALID_REPORT, failure(Code.INVALID_ARGUMENT))
        assertEquals(ReportUploadFailure.ALREADY_SUBMITTED, failure(Code.ALREADY_EXISTS))
    }

    private fun failure(code: Code) =
        ReportUploadFailure.from(FirebaseFirestoreException("test", code))
}
