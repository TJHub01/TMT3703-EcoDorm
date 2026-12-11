# EcoDorm prototype report

## Problem and scope

Studies have reported significant energy consumption in unoccupied dormitory spaces. Similar situations may occur in university residential colleges. EcoDorm gives residents a way to report suspected energy wastage to a Resident College Fellow (Felo), who can review the report and record its progress. Add verified references for the energy-use claim before submission.

## Prototype design

The Android application uses Firebase Authentication with email and password for demonstration accounts provisioned in the Firebase project. The student and Felo accounts simulate university roles. EcoDorm has no connection to official UNIMAS student records.

Students submit the issue type, location and description and can track submitted reports from My Reports. The app first saves report text locally under the signed-in account. If Firestore is unavailable or rejects the upload, My Reports retains the item as **Pending Upload**. The student can tap it to retry using the same report identifier. Firestore assigns a submission timestamp once it accepts the report. Older records with no stored timestamp display **Date unavailable**.

A Felo reviews reports through the workflow **Pending → In Progress → Done**. Students have no status controls. The supplied Firestore rules restrict status changes and deletion to the designated Felo account and enforce the transition order. Review and test those rules in a Firebase test project before deploying them to the demo project. The Firebase project administrator should provision and control the designated demo Felo account.

The app requests runtime camera permission and uses the device camera application to capture a preview. Camera is listed as an eligible hardware component in the stated project specification. The current implementation uses Android's camera activity contract. CameraX dependencies are present in the project. Captured previews stay on the device during the form session. Firebase Storage is deferred due to the billing requirement. The pending queue uses Android SharedPreferences. Room integration is deferred.

## Privacy and safety

Report only from places you are authorized to access. Stay out of private rooms, restricted areas and spaces belonging to other residents. Avoid capturing identifiable people or personal belongings. A photo should document only the suspected energy wastage. The current prototype previews the captured image locally and has no face-blurring or photo-upload workflow. Use synthetic locations and demo accounts for evaluation.

## Device testing and user evaluation

Use a test Firebase project with the supplied report rules, a provisioned student account, a second student account and the designated Felo account. Retain the actual outcomes of each check.

| Scenario | Expected result |
| --- | --- |
| Install and launch the debug APK | Sign-in screen opens and each demo account reaches its assigned dashboard. |
| Open an empty report list | The screen shows an empty or offline-cache message as appropriate. |
| Submit while offline, then close and reopen the app | My Reports displays the saved item as Pending Upload. |
| Reconnect and retry | The queue item becomes a submitted report with a server timestamp. Confirm one report in Firestore. |
| Sign in as the second student | The first student's queued and submitted reports are unavailable. |
| Review as Felo | Pending advances to In Progress, then to Done. |
| Attempt a student status update in a Firebase test environment | Firestore rejects the write. |
| Cancel and then confirm deletion on a disposable report | Cancel preserves the report. Confirm removes it and the list refreshes. |
| Deny camera permission, then grant it and capture a preview | Text submission remains available after denial. Capture displays a local preview after permission is granted. |

Invite consenting participants to try the student and Felo tasks with demo data. Record task completion, where participants needed help, and their feedback on navigation, pending-upload wording and deletion confirmation. Use anonymous participant identifiers. Report the actual participant count, observations and limitations before submission.

## Validation status

The cloud workspace built the debug and instrumented-test APKs, and the existing JVM test passed. The queue persistence test compiled into the instrumented-test APK. Device testing, Firebase rules integration testing and participant evaluation require separate execution. No participant results have been collected.
