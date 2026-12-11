package com.ecodorm.app

import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code

internal enum class ReportUploadFailure(val rejected: Boolean, val message: String) {
    CONNECTION(false, "Connection unavailable. Your report is saved and can be retried."),
    ACCESS(true, "Firebase denied this submission. Check that your account can submit reports."),
    INVALID_REPORT(true, "Firebase rejected the report data. Review the details and submit again."),
    ALREADY_SUBMITTED(true, "An earlier version of this report is already on Firebase. Discard this local copy to keep the submitted report."),
    OTHER(false, "Could not confirm the upload. Your report is saved and can be retried.");

    companion object {
        fun from(error: Exception?): ReportUploadFailure = when ((error as? FirebaseFirestoreException)?.code) {
            Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED -> CONNECTION
            Code.PERMISSION_DENIED, Code.UNAUTHENTICATED -> ACCESS
            Code.INVALID_ARGUMENT -> INVALID_REPORT
            Code.ALREADY_EXISTS -> ALREADY_SUBMITTED
            else -> OTHER
        }
    }
}
