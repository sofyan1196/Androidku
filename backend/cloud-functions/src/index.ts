import admin from 'firebase-admin';
import { getFirestore, FieldValue } from 'firebase-admin/firestore';
import { onCall, HttpsError } from 'firebase-functions/v2/https';
import { onDocumentCreated } from 'firebase-functions/v2/firestore';

if (!admin.apps.length) {
  admin.initializeApp();
}

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  'ai-studio-android-ourlittl-344cf49c-6714-49f5-b9b3-e040bab1d1e6';

const db = getFirestore(admin.app(), DATABASE_ID);

/**
 * Trusted Cloud Function untuk mengubah peran anggota keluarga.
 * Hanya ADMIN aktif dalam keluarga yang sama yang boleh memanggil fungsi ini.
 */
export const updateMemberRole = onCall(
  { region: 'asia-southeast2', enforceAppCheck: true },
  async (request) => {
    const callerUid = request.auth?.uid;
    if (!callerUid) {
      throw new HttpsError('unauthenticated', 'Pengguna harus login terlebih dahulu.');
    }

    const targetUid = String(request.data?.targetUid || '').trim();
    const newRole = String(request.data?.role || '').trim();

    if (!targetUid || (newRole !== 'ADMIN' && newRole !== 'FAMILY_MEMBER')) {
      throw new HttpsError('invalid-argument', 'targetUid dan role (ADMIN | FAMILY_MEMBER) wajib valid.');
    }

    const callerSnap = await db.collection('family_members').doc(callerUid).get();
    if (!callerSnap.exists || callerSnap.get('role') !== 'ADMIN' || callerSnap.get('status') !== 'ACTIVE') {
      throw new HttpsError('permission-denied', 'Hanya Administrator keluarga yang dapat mengubah peran.');
    }

    const familyId = callerSnap.get('familyId') as string;
    const targetRef = db.collection('family_members').doc(targetUid);
    const targetSnap = await targetRef.get();

    if (!targetSnap.exists || targetSnap.get('familyId') !== familyId) {
      throw new HttpsError('not-found', 'Anggota keluarga tidak ditemukan di ruang keluarga ini.');
    }

    await targetRef.update({
      role: newRole,
      updatedAt: FieldValue.serverTimestamp(),
    });

    return { ok: true, targetUid, role: newRole };
  }
);

/**
 * Trigger otomatis saat dokumen baru masuk ke koleksi `notifications`
 * untuk mengirimkan push notification FCM ke anggota keluarga tujuan.
 */
function resolveAndroidChannelId(moduleKey: string): string {
  switch (moduleKey.toLowerCase()) {
    case 'love_corner':
    case 'time_capsule':
      return 'family_love_capsule_v1';
    case 'baby_journal':
      return 'family_alshamira_updates_v1';
    default:
      return 'family_couple_chat_v1';
  }
}

export const sendFamilyNotificationPush = onDocumentCreated(
  {
    document: 'notifications/{notificationId}',
    database: DATABASE_ID,
    region: 'asia-southeast2',
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;

    const singleRecipient = typeof data.recipientUid === 'string' ? data.recipientUid.trim() : '';
    const legacyRecipients = Array.isArray(data.recipientUids) ? (data.recipientUids as string[]) : [];
    const recipientUids = Array.from(
      new Set([singleRecipient, ...legacyRecipients].filter((uid) => Boolean(uid)))
    );

    const createdBy = (data.createdBy as string) || '';
    const title = (data.title as string) || 'Our Little Home';
    const body = (data.body as string) || 'Ada pembaruan baru di rumah kita.';
    const moduleKey = (data.moduleKey as string) || 'couple_chat';

    const targets = recipientUids.filter((uid) => uid && uid !== createdBy);
    if (targets.length === 0) return;

    const tokens: string[] = [];
    for (const uid of targets) {
      const userSnap = await db.collection('users').doc(uid).get();
      const userTokens = (userSnap.get('fcmTokens') as string[]) || [];
      tokens.push(...userTokens.filter(Boolean));
    }

    const uniqueTokens = Array.from(new Set(tokens));
    if (uniqueTokens.length === 0) return;

    const channelId = resolveAndroidChannelId(moduleKey);
    await admin.messaging().sendEachForMulticast({
      tokens: uniqueTokens,
      notification: { title, body },
      android: {
        priority: 'high',
        notification: {
          channelId,
          sound: 'default',
        },
      },
      data: {
        moduleKey,
        title,
        body,
        notificationId: event.params.notificationId,
      },
    });
  }
);
