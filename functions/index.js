const functions = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
admin.initializeApp();

exports.sendChatMessagePush = functions.onDocumentCreated(
  "chats/{chatId}/messages/{messageId}",
  async (event) => {
    const message = event.data.data();
    const chatId = event.params.chatId;

    const chatDoc = await admin.firestore().collection("chats").doc(chatId).get();
    const chat = chatDoc.data();
    if (!chat) return;

    const receiverUid = message.receiverUid;


    const presenceSnap = await admin.database()
      .ref(`presence/${receiverUid}/activeChatId`)
      .get();
    if (presenceSnap.exists() && presenceSnap.val() === chatId) return;

    const receiverDoc = await admin.firestore().collection("users").doc(receiverUid).get();
    const fcmToken = receiverDoc.data()?.fcmToken;
    if (!fcmToken) return;

    const senderIsParent = message.senderUid === chat.parentUid;
    const senderName = senderIsParent ? "Parent" : chat.childName || "Child";

    await admin.messaging().send({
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
  }
);