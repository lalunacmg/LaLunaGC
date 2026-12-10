package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MenuCatalog
import com.example.data.StampeeLiveCard
import com.example.data.StampeeService
import com.example.data.UserProfile
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaCardElevated
import com.example.ui.theme.LunaEmberEnd
import com.example.ui.theme.LunaEmberMid
import com.example.ui.theme.LunaEmerald
import com.example.ui.theme.LunaGold
import com.example.ui.theme.LunaGoldLight
import com.example.ui.theme.LunaGreen
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary

import org.json.JSONObject

private class StampeeWebBridge(
    private val mainHandler: Handler = Handler(Looper.getMainLooper()),
    private val onCapturedContact: (name: String, phone: String) -> Unit,
    private val onIssuedCard: (cardUrl: String, name: String, phone: String) -> Unit,
    private val onUrlTransition: (url: String) -> Unit
) {
    @JavascriptInterface
    fun captureSignupContact(name: String?, phone: String?) {
        val cleanName = name.orEmpty().trim()
        val cleanPhone = phone.orEmpty().trim()
        mainHandler.post { onCapturedContact(cleanName, cleanPhone) }
    }

    @JavascriptInterface
    fun onCardIssued(uniqueId: String?, name: String?, phone: String?) {
        val cleanId = uniqueId.orEmpty().trim()
        val cleanName = name.orEmpty().trim()
        val cleanPhone = phone.orEmpty().trim()
        if (cleanId.isNotEmpty()) {
            val cardUrl = "https://stampee.co/${MenuCatalog.STAMPEE_SLUG}/$cleanId"
            mainHandler.post { onIssuedCard(cardUrl, cleanName, cleanPhone) }
        }
    }

    @JavascriptInterface
    fun onUrlChanged(url: String?) {
        val clean = url.orEmpty().trim()
        if (clean.isNotEmpty()) {
            mainHandler.post { onUrlTransition(clean) }
        }
    }
}

private fun buildStampeeJoinInjectionJs(
    prefillName: String,
    prefillPhone: String,
    prefillEmail: String
): String {
    val qName = JSONObject.quote(prefillName.trim())
    val qPhone = JSONObject.quote(prefillPhone.trim())
    val qEmail = JSONObject.quote(prefillEmail.trim())
    return """
(function() {
  if (!window.__lalunaFetchHooked && typeof window.fetch === 'function') {
    window.__lalunaFetchHooked = true;
    var origFetch = window.fetch.bind(window);
    window.fetch = function(input, init) {
      var reqUrl = (typeof input === 'string') ? input : (input && input.url ? input.url : '');
      return origFetch(input, init).then(function(resp) {
        try {
          if (reqUrl.indexOf('register_public_campaign_signup') !== -1 && resp && resp.ok) {
            resp.clone().json().then(function(data) {
              var uid = (data && (data.uniqueId || data.unique_id)) ? String(data.uniqueId || data.unique_id) : '';
              var outcome = data && data.outcome ? String(data.outcome) : '';
              if (uid && (outcome === 'issued' || outcome === 'redirect_existing') && window.LaLunaStampeeBridge) {
                var nInp = document.querySelector('#name, input[name="name"]');
                var mInp = document.querySelector('#mobile, input[name="mobile"], input[type="tel"]');
                window.LaLunaStampeeBridge.onCardIssued(uid, nInp ? nInp.value : '', mInp ? mInp.value : '');
              }
            }).catch(function() {});
          }
        } catch (e) {}
        return resp;
      });
    };
  }
  if (!window.__lalunaHistoryHooked && window.history) {
    window.__lalunaHistoryHooked = true;
    ['pushState', 'replaceState'].forEach(function(fn) {
      var orig = window.history[fn];
      if (typeof orig === 'function') {
        window.history[fn] = function() {
          var ret = orig.apply(this, arguments);
          try {
            if (window.LaLunaStampeeBridge) {
              window.LaLunaStampeeBridge.onUrlChanged(window.location.href);
            }
          } catch (e) {}
          return ret;
        };
      }
    });
  }
  function setReactInput(el, val) {
    if (!el || !val || (el.value && el.value.trim().length > 0) || el.dataset.lalunaPrefilled === '1') return;
    el.dataset.lalunaPrefilled = '1';
    var setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
    if (setter) {
      setter.call(el, val);
    } else {
      el.value = val;
    }
    el.dispatchEvent(new Event('input', { bubbles: true }));
    el.dispatchEvent(new Event('change', { bubbles: true }));
  }
  function applyPhoneRule() {
    if (!window.location.pathname.includes('/join/')) return;
    var labels = document.querySelectorAll('label');
    labels.forEach(function(lbl) {
      var txt = (lbl.textContent || '').trim();
      if (/mobile|phone/i.test(txt) && /optional/i.test(txt)) {
        lbl.textContent = txt.replace(/\(optional\)/i, '* (Required)');
      }
    });
    var mobileInput = document.querySelector('#mobile, input[name="mobile"], input[type="tel"]');
    var nameInput = document.querySelector('#name, input[name="name"]');
    var emailInput = document.querySelector('#email, input[name="email"], input[type="email"]');
    setReactInput(nameInput, $qName);
    setReactInput(mobileInput, $qPhone);
    setReactInput(emailInput, $qEmail);
    if (mobileInput) {
      mobileInput.required = true;
      mobileInput.setAttribute('aria-required', 'true');
      mobileInput.placeholder = '0917 123 4567 (Required)';
    }
    var form = mobileInput ? mobileInput.closest('form') : document.querySelector('form');
    if (form && !form.dataset.lalunaPhoneGuard) {
      form.dataset.lalunaPhoneGuard = '1';
      form.addEventListener('submit', function(ev) {
        var inp = document.querySelector('#mobile, input[name="mobile"], input[type="tel"]');
        var nInp = document.querySelector('#name, input[name="name"]');
        var raw = inp ? inp.value : '';
        var digits = raw.replace(/\D/g, '');
        if (digits.length < 7) {
          ev.preventDefault();
          ev.stopPropagation();
          if (inp) {
            inp.setCustomValidity('Mobile Number is required (at least 7 digits).');
            inp.reportValidity();
          }
          return false;
        }
        if (inp) inp.setCustomValidity('');
        if (window.LaLunaStampeeBridge) {
          window.LaLunaStampeeBridge.captureSignupContact(nInp ? nInp.value : '', raw);
        }
      }, true);
    }
  }
  applyPhoneRule();
  if (!window.__lalunaJoinObserver) {
    window.__lalunaJoinObserver = new MutationObserver(applyPhoneRule);
    window.__lalunaJoinObserver.observe(document.body, { childList: true, subtree: true });
  }
})();
""".trimIndent()
}

@Composable
fun LaLunaVisualLoyaltyCard(
    profile: UserProfile?,
    liveCard: StampeeLiveCard?,
    isLoadingLiveCard: Boolean,
    isSavingLoyalty: Boolean,
    syncError: String?,
    defaultName: String,
    defaultPhone: String,
    defaultEmail: String,
    isCloudSynced: Boolean,
    completedCardsCount: Int = 0,
    reEnrollNotice: String? = null,
    lastCompletedCardUrl: String? = null,
    lastCompletedCardId: String? = null,
    onSignUpWithStampee: (name: String, phone: String, email: String) -> Unit,
    onReEnrollLoyaltyCard: ((name: String, phone: String, email: String, previousCardUrl: String, previousCard: StampeeLiveCard?, onFinished: () -> Unit) -> Unit)? = null,
    onRestorePreviousCard: ((cardUrl: String) -> Unit)? = null,
    onMessageStaffForNewCard: ((completedCardId: String, memberName: String, memberPhone: String) -> Unit)? = null,
    onRefreshLiveCard: (String) -> Unit,
    onPinObservedCardUrl: ((cardUrl: String, observedPhone: String, observedName: String) -> Unit)? = null,
    onResetToSignup: (() -> Unit)? = null,
    onEditDetails: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val savedCardUrl = profile?.loyaltyCardUrl?.trim()
        ?.takeIf { MenuCatalog.isValidCustomerCardUrl(it) }
        .orEmpty()
    val uniqueId = MenuCatalog.extractStampeeCardUniqueId(savedCardUrl).orEmpty()
    val activeCardUrl = savedCardUrl.ifBlank { MenuCatalog.STAMPEE_PUBLIC_SIGNUP_URL }

    val memberName = liveCard?.customerName?.takeIf { it.isNotBlank() && it != "LaLuna Member" }
        ?: profile?.loyaltyName?.ifBlank { profile.name }?.ifBlank { "LaLuna Customer" }
        ?: "LaLuna Customer"
    val memberId = profile?.loyaltyMemberId?.ifBlank { "" }.orEmpty()

    var useWebSignupMode by remember(savedCardUrl) { mutableStateOf(false) }
    var signupName by remember(defaultName, profile?.loyaltyName, profile?.name) {
        mutableStateOf(
            profile?.loyaltyName?.ifBlank { profile.name }
                ?.ifBlank { defaultName }
                ?: defaultName
        )
    }
    var signupPhone by remember(defaultPhone, profile?.loyaltyPhone, profile?.phone) {
        mutableStateOf(
            profile?.loyaltyPhone?.ifBlank { profile.phone }
                ?.takeUnless { it == "Pending" }
                ?: defaultPhone
        )
    }
    var signupEmail by remember(defaultEmail, profile?.email) {
        mutableStateOf(profile?.email?.ifBlank { defaultEmail } ?: defaultEmail)
    }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val phoneDigitsOk = StampeeService.isValidPhoneNumber(signupPhone)
    val showPhoneError = attemptedSubmit && !phoneDigitsOk
    val showNameError = attemptedSubmit && signupName.trim().isEmpty()

    var currentBrowserUrl by remember(activeCardUrl) { mutableStateOf(activeCardUrl) }
    val isViewingIssuedCard = MenuCatalog.isValidCustomerCardUrl(currentBrowserUrl) || savedCardUrl.isNotBlank()
    var showReEnrollDialog by remember(savedCardUrl) { mutableStateOf(false) }
    val isCurrentCardCompleted = liveCard?.isCompleted == true

    val infiniteTransition = rememberInfiniteTransition(label = "loyalty_glow")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.40f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            LunaGold.copy(alpha = 0.72f),
            LunaOrange.copy(alpha = 0.55f),
            LunaBorder,
            LunaGreen.copy(alpha = 0.55f)
        )
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .testTag("full_visual_loyalty_card"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, borderBrush),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF281408),
                            LunaEmberMid,
                            Color(0xFF141816),
                            LunaEmberEnd
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 700f)
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(LunaGold.copy(alpha = glowPulse), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.08f),
                            radius = size.width * 0.58f
                        ),
                        radius = size.width * 0.58f,
                        center = Offset(size.width * 0.92f, size.height * 0.08f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(LunaGreen.copy(alpha = glowPulse * 0.55f), Color.Transparent),
                            center = Offset(size.width * 0.06f, size.height * 0.95f),
                            radius = size.width * 0.48f
                        ),
                        radius = size.width * 0.48f,
                        center = Offset(size.width * 0.06f, size.height * 0.95f)
                    )
                    drawCircle(
                        color = LunaGold.copy(alpha = 0.07f),
                        radius = size.height * 0.58f,
                        center = Offset(size.width * 0.96f, size.height * 0.35f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Top Brand & Status Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.laluna_logo_horizontal),
                        contentDescription = stringResource(R.string.cd_brand_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(26.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusChip(
                            icon = Icons.Filled.Lock,
                            text = "STAFF-STAMPED",
                            tint = LunaGoldLight,
                            containerColor = LunaGold.copy(alpha = 0.16f),
                            borderColor = LunaGold.copy(alpha = 0.45f)
                        )
                        StatusChip(
                            icon = if (isCloudSynced) Icons.Filled.CloudDone else Icons.Filled.VerifiedUser,
                            text = if (isViewingIssuedCard) "STAMPEE LIVE" else "SIGN UP",
                            tint = LunaEmerald,
                            containerColor = if (isCloudSynced || isViewingIssuedCard) LunaGreen.copy(alpha = 0.22f) else LunaCardElevated,
                            borderColor = if (isCloudSynced || isViewingIssuedCard) LunaEmerald.copy(alpha = 0.55f) else LunaBorder
                        )
                    }
                }

                // Header & Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                    append(memberName)
                                }
                                if (memberId.isNotBlank()) {
                                    append(" • ")
                                    withStyle(
                                        SpanStyle(
                                            color = LunaGoldLight,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    ) {
                                        append(memberId)
                                    }
                                }
                            },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (savedCardUrl.isNotBlank()) {
                                "Synced live with Stampee (${liveCard?.campaignName ?: "Loyalty Card"})"
                            } else {
                                "Register below — syncs straight to La Luna's Stampee account!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LunaTextSecondary,
                            maxLines = 2
                        )
                        if (completedCardsCount > 0) {
                            Spacer(modifier = Modifier.height(2.dp))
                            StatusChip(
                                icon = Icons.Filled.EmojiEvents,
                                text = if (completedCardsCount == 1) "1 COMPLETED CARD" else "$completedCardsCount COMPLETED CARDS",
                                tint = LunaGoldLight,
                                containerColor = LunaGold.copy(alpha = 0.16f),
                                borderColor = LunaGold.copy(alpha = 0.45f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (savedCardUrl.isNotBlank() && onResetToSignup != null) {
                            Text(
                                text = "SWITCH",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaTextSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onResetToSignup)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("loyalty_card_switch_button")
                            )
                        }
                        if (onEditDetails != null) {
                            Text(
                                text = if (savedCardUrl.isNotBlank()) "EDIT" else "LINK URL",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaOrangeLight,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onEditDetails)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("loyalty_card_edit_link_button")
                            )
                        }
                    }
                }

                if (savedCardUrl.isBlank()) {
                    if (!reEnrollNotice.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = LunaGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LunaGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reenroll_notice_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = LunaGoldLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "8-STAMP CARD COMPLETED • RE-ENROLLMENT",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LunaGoldLight
                                    )
                                }
                                Text(
                                    text = reEnrollNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LunaTextPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (onMessageStaffForNewCard != null) {
                                        OutlinedButton(
                                            onClick = {
                                                onMessageStaffForNewCard(
                                                    lastCompletedCardId.orEmpty(),
                                                    signupName.trim().ifBlank { memberName },
                                                    signupPhone.trim()
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("reenroll_message_staff_button"),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, LunaOrangeLight.copy(alpha = 0.7f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LunaOrangeLight)
                                        ) {
                                            Text(
                                                text = "Message Staff",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    if (!lastCompletedCardUrl.isNullOrBlank() && onRestorePreviousCard != null) {
                                        OutlinedButton(
                                            onClick = { onRestorePreviousCard(lastCompletedCardUrl) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("restore_completed_card_button"),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, LunaBorder),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LunaTextPrimary)
                                        ) {
                                            Text(
                                                text = "View Old Card",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Toggle between Instant Sync Signup & Stampee Web Form
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModeTogglePill(
                            label = "Instant App Signup",
                            selected = !useWebSignupMode,
                            onClick = { useWebSignupMode = false },
                            modifier = Modifier.weight(1f)
                        )
                        ModeTogglePill(
                            label = "Stampee Web Form",
                            selected = useWebSignupMode,
                            onClick = {
                                if (!reEnrollNotice.isNullOrBlank()) {
                                    runCatching {
                                        CookieManager.getInstance().removeAllCookies(null)
                                        CookieManager.getInstance().flush()
                                        WebStorage.getInstance().deleteAllData()
                                    }
                                }
                                useWebSignupMode = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!useWebSignupMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = signupName,
                                onValueChange = { if (it.length <= 80) signupName = it },
                                label = { Text("Full Name *", fontWeight = FontWeight.SemiBold) },
                                placeholder = { Text("Juan Dela Cruz", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                                singleLine = true,
                                isError = showNameError,
                                supportingText = if (showNameError) {
                                    { Text("Full Name is required.", color = Color(0xFFFCA5A5)) }
                                } else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stampee_signup_name_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = loyaltyFieldColors()
                            )

                            OutlinedTextField(
                                value = signupPhone,
                                onValueChange = { if (it.length <= 30) signupPhone = it },
                                label = { Text("Mobile Number * (Required)", fontWeight = FontWeight.Bold) },
                                placeholder = { Text("0917 123 4567", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                                singleLine = true,
                                isError = showPhoneError,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                supportingText = {
                                    Text(
                                        text = if (showPhoneError) {
                                            "Required: enter at least 7 digits."
                                        } else {
                                            "Required — syncs your stamps with LaLuna Cafe staff."
                                        },
                                        color = if (showPhoneError) Color(0xFFFCA5A5) else LunaTextSecondary
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stampee_signup_phone_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = loyaltyFieldColors()
                            )

                            OutlinedTextField(
                                value = signupEmail,
                                onValueChange = { if (it.length <= 120) signupEmail = it },
                                label = { Text("Email (Optional)", fontWeight = FontWeight.Medium) },
                                placeholder = { Text("you@email.com", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stampee_signup_email_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = loyaltyFieldColors()
                            )

                            if (!syncError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF7F1D1D).copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = syncError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFFECACA),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    attemptedSubmit = true
                                    if (signupName.trim().isNotEmpty() && phoneDigitsOk) {
                                        onSignUpWithStampee(signupName, signupPhone, signupEmail)
                                    }
                                },
                                enabled = !isSavingLoyalty,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("stampee_signup_submit_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LunaOrange,
                                    contentColor = Color.White
                                )
                            ) {
                                if (isSavingLoyalty) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "SYNCING WITH STAMPEE…",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "CREATE & SYNC MY STAMPEE CARD ★",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    } else {
                        StampeeCardWebView(
                            url = activeCardUrl,
                            savedCardUrl = savedCardUrl,
                            prefillName = signupName,
                            prefillPhone = signupPhone,
                            prefillEmail = signupEmail,
                            webViewHeight = 460.dp,
                            onCurrentUrlChanged = { currentBrowserUrl = it },
                            onAutoSaveCardUrl = onPinObservedCardUrl
                        )
                    }
                } else {
                    // Live Synced Stamp Summary + Actual Native Stampee Card (with QR & History)
                    LiveStampProgressBanner(
                        uniqueId = uniqueId,
                        liveCard = liveCard,
                        isLoading = isLoadingLiveCard,
                        onRefresh = { if (uniqueId.isNotBlank()) onRefreshLiveCard(uniqueId) },
                        onOpenReEnroll = if (isCurrentCardCompleted && onReEnrollLoyaltyCard != null) {
                            { showReEnrollDialog = true }
                        } else null
                    )

                    NativeStampeeDigitalCard(
                        savedCardUrl = savedCardUrl,
                        uniqueId = uniqueId,
                        memberName = memberName,
                        liveCard = liveCard,
                        isLoading = isLoadingLiveCard,
                        onRefresh = { if (uniqueId.isNotBlank()) onRefreshLiveCard(uniqueId) },
                        onOpenReEnroll = if (isCurrentCardCompleted && onReEnrollLoyaltyCard != null) {
                            { showReEnrollDialog = true }
                        } else null
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Text(
                    text = buildAnnotatedString {
                        append("Collect ")
                        withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.ExtraBold)) {
                            append("7 stamps")
                        }
                        append(" — your ")
                        withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                            append("8th drink is FREE!")
                        }
                        append(" Stamps are added by ")
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                            append("Cafe staff")
                        }
                        append(" via Stampee.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = LunaTextSecondary
                )
            }
        }
    }

    if (showReEnrollDialog && onReEnrollLoyaltyCard != null) {
        ReEnrollLoyaltyCardDialog(
            uniqueId = uniqueId,
            liveCard = liveCard,
            initialName = signupName.ifBlank { memberName },
            initialPhone = signupPhone,
            initialEmail = signupEmail,
            isSaving = isSavingLoyalty,
            syncError = syncError,
            onDismiss = { if (!isSavingLoyalty) showReEnrollDialog = false },
            onConfirmReEnroll = { name, phone, email ->
                onReEnrollLoyaltyCard(name, phone, email, savedCardUrl, liveCard) {
                    showReEnrollDialog = false
                }
            }
        )
    }
}

@Composable
private fun ReEnrollLoyaltyCardDialog(
    uniqueId: String,
    liveCard: StampeeLiveCard?,
    initialName: String,
    initialPhone: String,
    initialEmail: String,
    isSaving: Boolean,
    syncError: String?,
    onDismiss: () -> Unit,
    onConfirmReEnroll: (name: String, phone: String, email: String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var attempted by remember { mutableStateOf(false) }

    val phoneOk = StampeeService.isValidPhoneNumber(phone)
    val nameOk = name.trim().isNotEmpty()
    val isRedeemed = liveCard?.isRedeemed == true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LunaCard,
        titleContentColor = Color.White,
        textContentColor = LunaTextPrimary,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(LunaGreen.copy(alpha = 0.22f))
                    .border(1.dp, LunaEmerald.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Autorenew,
                    contentDescription = null,
                    tint = LunaEmerald,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "Re-Enroll for a New Card",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LunaGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, LunaGold.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = if (isRedeemed) {
                            "Your 8-stamp card ($uniqueId) is completed & redeemed! Confirm your details below to receive a brand-new loyalty card starting at 0 stamps."
                        } else {
                            "Your 8-stamp card ($uniqueId) is complete! Make sure Cafe staff has redeemed your FREE 8th drink first, then confirm below to get a brand-new loyalty card."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Full Name *", fontWeight = FontWeight.SemiBold) },
                    singleLine = true,
                    isError = attempted && !nameOk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reenroll_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = loyaltyFieldColors()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 30) phone = it },
                    label = { Text("Mobile Number * (Required)", fontWeight = FontWeight.SemiBold) },
                    singleLine = true,
                    isError = attempted && !phoneOk,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    supportingText = if (attempted && !phoneOk) {
                        { Text("Enter at least 7 digits.", color = Color(0xFFFCA5A5)) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reenroll_phone_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = loyaltyFieldColors()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { if (it.length <= 120) email = it },
                    label = { Text("Email (Optional)", fontWeight = FontWeight.Medium) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reenroll_email_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = loyaltyFieldColors()
                )

                if (!syncError.isNullOrBlank()) {
                    Text(
                        text = syncError,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFCA5A5)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (nameOk && phoneOk) {
                        onConfirmReEnroll(name, phone, email)
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LunaOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_reenroll_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ENROLLING…", fontWeight = FontWeight.ExtraBold)
                } else {
                    Text(
                        text = stringResource(R.string.action_confirm_reenroll),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
                modifier = Modifier.testTag("cancel_reenroll_button")
            ) {
                Text("Cancel", color = LunaTextSecondary, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun LiveStampProgressBanner(
    uniqueId: String,
    liveCard: StampeeLiveCard?,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenReEnroll: (() -> Unit)? = null
) {
    val total = MenuCatalog.POINTS_FOR_FREE_DRINK
    val stamps = (liveCard?.stamps ?: 0).coerceAtLeast(0)
    val capped = stamps.coerceAtMost(total)
    val unlocked = stamps >= total

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, LunaEmerald.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$stamps / $total STAMPS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = LunaGoldLight
                    )
                    Text(
                        text = if (unlocked) {
                            "8th Drink is FREE — Reward Unlocked! • ID: $uniqueId"
                        } else {
                            "${total - capped} more stamp(s) — 8th Drink is FREE! • ID: $uniqueId"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unlocked) LunaEmerald else LunaTextSecondary,
                        fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("sync_live_stamps_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = LunaEmerald,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Sync live stamps",
                            tint = LunaEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 1..total) {
                    val filled = i <= capped
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) LunaOrange.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.06f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (filled) LunaGoldLight else LunaBorder,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (filled) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Text(
                                text = "$i",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LunaTextSecondary
                            )
                        }
                    }
                }
                // 8th Drink FREE Reward Slot
                Surface(
                    modifier = Modifier.height(30.dp),
                    shape = CircleShape,
                    color = if (unlocked) LunaGreen.copy(alpha = 0.28f) else LunaGold.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.2.dp,
                        if (unlocked) LunaEmerald else LunaGold.copy(alpha = 0.65f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalCafe,
                            contentDescription = "8th Drink Free",
                            tint = if (unlocked) LunaEmerald else LunaGoldLight,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "FREE",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = if (unlocked) LunaEmerald else LunaGoldLight
                        )
                    }
                }
            }

            if (onOpenReEnroll != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenReEnroll)
                        .testTag("banner_reenroll_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = LunaGreen.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, LunaEmerald.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Autorenew,
                            contentDescription = null,
                            tint = LunaEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "8-STAMP COMPLETE • TAP TO RE-ENROLL FOR NEW CARD",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = LunaEmerald,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) LunaOrange else Color.Black.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, if (selected) LunaOrange else LunaBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) Color.White else LunaTextSecondary
            )
        }
    }
}

@Composable
private fun StatusChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
    containerColor: Color,
    borderColor: Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = tint
            )
        }
    }
}

@Composable
private fun loyaltyFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LunaOrange,
    unfocusedBorderColor = LunaBorder,
    errorBorderColor = Color(0xFFF87171),
    focusedContainerColor = LunaCard.copy(alpha = 0.9f),
    unfocusedContainerColor = LunaCard.copy(alpha = 0.9f),
    errorContainerColor = LunaCard.copy(alpha = 0.9f),
    focusedTextColor = LunaTextPrimary,
    unfocusedTextColor = LunaTextPrimary,
    errorTextColor = LunaTextPrimary
)

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun StampeeCardWebView(
    url: String,
    savedCardUrl: String,
    prefillName: String = "",
    prefillPhone: String = "",
    prefillEmail: String = "",
    webViewHeight: Dp,
    onCurrentUrlChanged: (String) -> Unit = {},
    onAutoSaveCardUrl: ((cardUrl: String, observedPhone: String, observedName: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var currentUrl by remember(url) { mutableStateOf(url) }
    var lastPropUrl by remember { mutableStateOf(url) }
    var canGoBack by remember { mutableStateOf(false) }
    var capturedPhone by remember { mutableStateOf(prefillPhone) }
    var capturedName by remember { mutableStateOf(prefillName) }
    val joinInjectionJs = remember(prefillName, prefillPhone, prefillEmail) {
        buildStampeeJoinInjectionJs(prefillName, prefillPhone, prefillEmail)
    }

    val isPersonalCardActive = MenuCatalog.isValidCustomerCardUrl(currentUrl) ||
        MenuCatalog.isValidCustomerCardUrl(savedCardUrl)

    fun handleObservedUrl(observed: String?, overridePhone: String = "", overrideName: String = "") {
        val clean = observed?.trim().orEmpty()
        if (clean.isBlank()) return
        currentUrl = clean
        onCurrentUrlChanged(clean)
        if (MenuCatalog.isValidCustomerCardUrl(clean) && clean != savedCardUrl) {
            val phoneToSave = overridePhone.ifBlank { capturedPhone }
            val nameToSave = overrideName.ifBlank { capturedName }
            onAutoSaveCardUrl?.invoke(clean, phoneToSave, nameToSave)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, LunaBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (canGoBack) {
                        IconButton(
                            onClick = { webViewRef?.goBack() },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back in Stampee",
                                tint = LunaTextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isPersonalCardActive) {
                            "STAMPEE LIVE CARD • SYNCED"
                        } else {
                            "IN-APP STAMPEE SIGNUP (PHONE REQUIRED)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isPersonalCardActive) LunaEmerald else LunaGoldLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }

                IconButton(
                    onClick = { webViewRef?.reload() },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("stampee_webview_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh Stampee card",
                        tint = LunaOrangeLight,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(webViewHeight),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFFF7ED),
            border = BorderStroke(1.dp, LunaBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(android.graphics.Color.parseColor("#FFF7ED"))
                            setLayerType(View.LAYER_TYPE_SOFTWARE, null)

                            val cookieManager = CookieManager.getInstance()
                            cookieManager.setAcceptCookie(true)
                            cookieManager.setAcceptThirdPartyCookies(this, true)

                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.setSupportMultipleWindows(false)
                            settings.loadWithOverviewMode = false
                            settings.useWideViewPort = false
                            isNestedScrollingEnabled = true

                            addJavascriptInterface(
                                StampeeWebBridge(
                                    onCapturedContact = { name, phone ->
                                        if (name.isNotBlank()) capturedName = name
                                        if (phone.isNotBlank()) capturedPhone = phone
                                    },
                                    onIssuedCard = { cardUrl, name, phone ->
                                        if (name.isNotBlank()) capturedName = name
                                        if (phone.isNotBlank()) capturedPhone = phone
                                        handleObservedUrl(cardUrl, phone, name)
                                    },
                                    onUrlTransition = { transitionedUrl ->
                                        handleObservedUrl(transitionedUrl)
                                    }
                                ),
                                "LaLunaStampeeBridge"
                            )

                            setOnTouchListener { v, event ->
                                when (event.action) {
                                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                        v.parent?.requestDisallowInterceptTouchEvent(true)
                                    }
                                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                        v.parent?.requestDisallowInterceptTouchEvent(false)
                                    }
                                }
                                false
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val target = request?.url?.toString().orEmpty()
                                    return !(target.startsWith("https://") || target.startsWith("http://"))
                                }

                                override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                                    super.onPageFinished(view, finishedUrl)
                                    canGoBack = view?.canGoBack() == true
                                    handleObservedUrl(finishedUrl)
                                    if (finishedUrl?.contains("stampee.co") == true) {
                                        view?.evaluateJavascript(joinInjectionJs, null)
                                    }
                                    CookieManager.getInstance().flush()
                                }

                                override fun doUpdateVisitedHistory(
                                    view: WebView?,
                                    visitedUrl: String?,
                                    isReload: Boolean
                                ) {
                                    super.doUpdateVisitedHistory(view, visitedUrl, isReload)
                                    canGoBack = view?.canGoBack() == true
                                    handleObservedUrl(visitedUrl)
                                    if (visitedUrl?.contains("stampee.co") == true) {
                                        view?.evaluateJavascript(joinInjectionJs, null)
                                    }
                                }
                            }
                            webViewRef = this
                            loadUrl(url)
                        }
                    },
                    update = { webView ->
                        webViewRef = webView
                        if (lastPropUrl != url && url.startsWith("https://")) {
                            lastPropUrl = url
                            if (webView.url != url && currentUrl != url) {
                                currentUrl = url
                                webView.loadUrl(url)
                            }
                        } else if (webView.url.isNullOrBlank() && url.startsWith("https://")) {
                            webView.loadUrl(url)
                        }
                    }
                )

                if (loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.TopCenter),
                        color = LunaOrange,
                        trackColor = LunaSurfaceDark
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberQrImageBitmap(content: String, sizePx: Int = 512): ImageBitmap? {
    return remember(content, sizePx) {
        if (content.isBlank()) return@remember null
        runCatching {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) {
                        android.graphics.Color.BLACK
                    } else {
                        android.graphics.Color.WHITE
                    }
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
private fun NativeStampeeDigitalCard(
    savedCardUrl: String,
    uniqueId: String,
    memberName: String,
    liveCard: StampeeLiveCard?,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenReEnroll: (() -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current
    var showQrAndHistory by remember(uniqueId) { mutableStateOf(false) }

    val total = MenuCatalog.POINTS_FOR_FREE_DRINK
    val stamps = (liveCard?.stamps ?: 0).coerceAtLeast(0)
    val capped = stamps.coerceAtMost(total)
    val unlocked = stamps >= total
    val isRedeemed = liveCard?.isRedeemed == true
    val isCompleted = liveCard?.isCompleted == true

    val cardBg = Color(0xFFFFF7ED)
    val cardBorder = Color(0xFFFED7AA)
    val titleOrange = Color(0xFFF15500)
    val stampActiveBg = Color(0xFFFDBA74)
    val stampInactiveBg = Color(0xFFFFEDD5)
    val iconActiveTint = Color(0xFF9A3412)
    val iconInactiveTint = Color(0xFFEA580C)

    val scanUrl = liveCard?.qrScanUrl?.takeIf { it.isNotBlank() }
        ?: "https://stampee.co/${MenuCatalog.STAMPEE_SLUG}/scan/$uniqueId"
    val qrBitmap = rememberQrImageBitmap(scanUrl)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Card Header Strip with Front / QR & Log Switcher
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, LunaBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (showQrAndHistory) "STAMPEE QR & LOG" else "STAMPEE LIVE CARD • SYNCED",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    color = LunaEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showQrAndHistory = !showQrAndHistory }
                            .testTag("stampee_card_flip_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = LunaOrange.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, LunaOrange.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (showQrAndHistory) Icons.Filled.CardGiftcard else Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = LunaOrangeLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (showQrAndHistory) "STAMP CARD" else "QR & LOG",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaOrangeLight
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        enabled = !isLoading,
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("stampee_card_refresh_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = LunaOrangeLight,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh Stampee card",
                                tint = LunaOrangeLight,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Actual Live Stampee Card Canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("native_stampee_card_surface"),
            shape = RoundedCornerShape(22.dp),
            color = cardBg,
            border = BorderStroke(1.5.dp, cardBorder)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Stampee Card Background Artwork (when available)
                val bgUrl = liveCard?.backgroundImageUrl.orEmpty()
                if (bgUrl.isNotBlank() && !showQrAndHistory) {
                    AsyncImage(
                        model = bgUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(liveCard?.backgroundOpacity ?: 0.22f)
                    )
                }

                if (!showQrAndHistory) {
                    // FRONT: Actual LaLuna Stampee Stamp Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Top Row: Status & Quick QR Flip Icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isRedeemed) Color(0xFFE5E7EB) else Color(0xFFFFEDD5),
                                border = BorderStroke(1.dp, cardBorder)
                            ) {
                                Text(
                                    text = if (isRedeemed) "REDEEMED" else "${liveCard?.status?.uppercase() ?: "ACTIVE"}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isRedeemed) Color(0xFF4B5563) else iconActiveTint,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { showQrAndHistory = true },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, cardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = "Show QR code and stamp history",
                                        tint = titleOrange,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        // Circular Brand Logo from Stampee
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(stampInactiveBg)
                                .border(3.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            val logoUrl = liveCard?.logoImageUrl.orEmpty()
                            if (logoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = logoUrl,
                                    contentDescription = "LaLuna Stampee Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.laluna_logo_horizontal),
                                    contentDescription = "LaLuna Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Card Title & Tagline
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = (liveCard?.campaignName ?: "LOYALTY CARD").uppercase(),
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp,
                                color = titleOrange,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Collect 7 stamps — your 8th drink is FREE!",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = iconActiveTint,
                                textAlign = TextAlign.Center
                            )
                        }

                        // 4x2 Stamp Grid (7 Stamps + 8th FREE Reward Cup)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val rows = listOf(1..4, 5..8)
                            rows.forEach { range ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                                ) {
                                    range.forEach { slot ->
                                        if (slot <= total) {
                                            val filled = slot <= capped
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .background(if (filled) stampActiveBg else stampInactiveBg)
                                                    .border(
                                                        width = if (filled) 2.dp else 1.2.dp,
                                                        color = if (filled) titleOrange else iconInactiveTint.copy(alpha = 0.4f),
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (filled) {
                                                    Icon(
                                                        imageVector = Icons.Filled.LocalCafe,
                                                        contentDescription = "Stamp $slot collected",
                                                        tint = iconActiveTint,
                                                        modifier = Modifier.size(26.dp)
                                                    )
                                                } else {
                                                    Text(
                                                        text = "$slot",
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = iconInactiveTint.copy(alpha = 0.65f)
                                                    )
                                                }
                                            }
                                        } else {
                                            // 8th Drink FREE Slot
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .background(if (unlocked) Color(0xFF16A34A) else Color(0xFFFEF3C7))
                                                    .border(
                                                        width = 2.dp,
                                                        color = if (unlocked) Color(0xFF15803D) else titleOrange,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CardGiftcard,
                                                        contentDescription = "8th Drink Free",
                                                        tint = if (unlocked) Color.White else titleOrange,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "FREE",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = if (unlocked) Color.White else titleOrange
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Reward Callout & Re-Enroll CTA when 8-Stamp Card is Completed
                        if (isCompleted) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFDCFCE7),
                                border = BorderStroke(1.dp, Color(0xFF86EFAC))
                            ) {
                                Text(
                                    text = if (isRedeemed) {
                                        "🏆 8-Stamp Card Redeemed! Re-enroll below to get a brand-new loyalty card."
                                    } else {
                                        "🎉 8-Stamp Card Completed! Claim your FREE 8th drink with Cafe staff, then re-enroll for a new card."
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF166534),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }

                            if (onOpenReEnroll != null) {
                                Button(
                                    onClick = onOpenReEnroll,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("reenroll_loyalty_card_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = titleOrange,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Autorenew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "RE-ENROLL & GET NEW CARD ★",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Reward: 8th Drink FREE (${liveCard?.rewardName ?: "Free Drink"})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = titleOrange,
                                textAlign = TextAlign.Center
                            )
                        }

                        HorizontalDivider(color = cardBorder)

                        // Customer Identity & Last Visit Footer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Issued to $memberName",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = iconActiveTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (!liveCard?.lastVisit.isNullOrBlank()) {
                                        "Last visit: ${liveCard?.lastVisit}"
                                    } else {
                                        "Tap QR & Log for staff scanner"
                                    },
                                    fontSize = 11.sp,
                                    color = iconInactiveTint
                                )
                            }
                            TextButton(onClick = { showQrAndHistory = true }) {
                                Text(
                                    text = "SHOW QR",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = titleOrange
                                )
                            }
                        }
                    }
                } else {
                    // BACK: Scannable Stampee QR Code + Activity Log
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = Color(0xFF6B7280),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "QR CODE & ACTIVITY LOG",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF6B7280)
                                )
                            }
                            TextButton(onClick = { showQrAndHistory = false }) {
                                Text(
                                    text = "BACK TO CARD",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = titleOrange
                                )
                            }
                        }

                        if (qrBitmap != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.5.dp, Color(0xFFE5E7EB))
                            ) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = "Stampee Loyalty QR Code",
                                    filterQuality = FilterQuality.None,
                                    modifier = Modifier
                                        .size(196.dp)
                                        .padding(10.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Issued to $memberName",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1F2937)
                            )
                            Text(
                                text = "Card ID: $uniqueId",
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF6B7280),
                                textAlign = TextAlign.Center
                            )
                        }

                        HorizontalDivider(color = Color(0xFFF3F4F6))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ACTIVITY LOG",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF9CA3AF)
                            )
                            val history = liveCard?.history.orEmpty()
                            if (history.isEmpty()) {
                                Text(
                                    text = "No stamp activity yet — show this QR code to Cafe staff on your next order!",
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B7280)
                                )
                            } else {
                                history.take(6).forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.title,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF111827)
                                            )
                                            if (entry.date.isNotBlank()) {
                                                Text(
                                                    text = entry.date,
                                                    fontSize = 10.5.sp,
                                                    color = Color(0xFF9CA3AF)
                                                )
                                            }
                                        }
                                        if (entry.amount != 0) {
                                            Text(
                                                text = if (entry.amount > 0) "+${entry.amount}" else "${entry.amount}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (entry.amount > 0) Color(0xFF16A34A) else Color(0xFFEF4444)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (savedCardUrl.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    runCatching { uriHandler.openUri(savedCardUrl) }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    tint = titleOrange,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "OPEN ON STAMPEE.CO",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = titleOrange
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
