const functions = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
admin.initializeApp();

exports.sendSosPush = functions.onDocumentCreated("alerts/{alertId}", async (event) => {
  const alert = event.data.data();
  const alertId = event.params.alertId;
  console.log(`[SOS_DEBUG] Triggered for alertId=${alertId}, type=${alert.type}, status=${alert.status}`);

  if (alert.type !== "SOS" || alert.status !== "ACTIVE") {
    console.log("[SOS_DEBUG] Skipped: not an active SOS alert");
    return;
  }

  const parentDoc = await admin.firestore().collection("users").doc(alert.parentUid).get();
  const fcmToken = parentDoc.data()?.fcmToken;
  console.log(`[SOS_DEBUG] parentUid=${alert.parentUid}, fcmToken=${fcmToken ? fcmToken.substring(0, 12) + "..." : "MISSING"}`);

  if (!fcmToken) {
    console.error(`[SOS_DEBUG] ABORTED: no fcmToken found for parentUid=${alert.parentUid}`);
    return;
  }

  try {
    const response = await admin.messaging().send({
      token: fcmToken,
      data: {
        type: "SOS_ALERT",
        alertId: alertId,
        childName: alert.childName || "Your child"
      },
      android: { priority: "high" }
    });
    console.log(`[SOS_DEBUG] Push sent successfully: ${response}`);
  } catch (error) {
    console.error(`[SOS_DEBUG] Push send FAILED: code=${error.code} message=${error.message}`);
  }
});

exports.sendChatMessagePush = functions.onDocumentCreated(
  "chats/{chatId}/messages/{messageId}",
  async (event) => {
    const message = event.data.data();
    const chatId = event.params.chatId;
    console.log(`[CHAT_NOTIFICATION] Triggered for chatId=${chatId}, senderUid=${message.senderUid}`);

    const chatDoc = await admin.firestore().collection("chats").doc(chatId).get();
    const chat = chatDoc.data();
    if (!chat) {
      console.error(`[CHAT_NOTIFICATION] ABORTED: chat document not found for chatId=${chatId}`);
      return;
    }

    const receiverUid = message.receiverUid;

    const presenceSnap = await admin.database().ref(`presence/${receiverUid}/activeChatId`).get();
    const activeChatId = presenceSnap.exists() ? presenceSnap.val() : null;
    console.log(`[CHAT_NOTIFICATION] receiverUid=${receiverUid}, activeChatId=${activeChatId}`);

    if (activeChatId === chatId) {
      console.log("[CHAT_NOTIFICATION] Skipped: receiver is currently viewing this exact chat");
      return;
    }

    const receiverDoc = await admin.firestore().collection("users").doc(receiverUid).get();
    const fcmToken = receiverDoc.data()?.fcmToken;
    console.log(`[CHAT_NOTIFICATION] fcmToken=${fcmToken ? fcmToken.substring(0, 12) + "..." : "MISSING"}`);

    if (!fcmToken) {
      console.error(`[CHAT_NOTIFICATION] ABORTED: no fcmToken found for receiverUid=${receiverUid}`);
      return;
    }

    const senderIsParent = message.senderUid === chat.parentUid;
    const senderName = senderIsParent ? "Parent" : chat.childName || "Child";

    try {
      const response = await admin.messaging().send({
        token: fcmToken,
        data: {
          type: "CHAT_MESSAGE",
          chatId: chatId,
          parentUid: chat.parentUid,
          childUid: chat.childUid,
          senderName: senderName,
          text: message.message || ""
        },
        android: { priority: "high" }
      });
      console.log(`[CHAT_NOTIFICATION] Push sent successfully: ${response}`);
    } catch (error) {
      console.error(`[CHAT_NOTIFICATION] Push send FAILED: code=${error.code} message=${error.message}`);
    }
  }
);