const functions = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
admin.initializeApp();

exports.sendSosPush = functions.onDocumentCreated("alerts/{alertId}", async (event) => {
  const alert = event.data.data();

  if (alert.type !== "SOS" || alert.status !== "ACTIVE") return;

  const parentDoc = await admin.firestore().collection("users").doc(alert.parentUid).get();
  const fcmToken = parentDoc.data()?.fcmToken;

  if (!fcmToken) return;

  await admin.messaging().send({
    token: fcmToken,
    data: {
      type: "SOS_ALERT",
      alertId: event.params.alertId,
      childName: alert.childName || "Your child"
    },
    android: {
      priority: "high"
    }
  });
});