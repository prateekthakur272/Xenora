package io.github.prateekthakur272.xenora.presentation.common

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.R
import kotlinx.coroutines.launch

/**
 * The app's illustrations. Each is a vector drawable in `res/drawable` (`ill_*.xml`) with a dark-mode twin in
 * `res/drawable-night`, in one style: pastel brand-blue fills inside dark outlines on a pale disc, with sparkles and
 * little "pop" marks. To change one, edit its XML; to add one, add the drawable and an entry here.
 */
enum class Illustration(@DrawableRes val drawable: Int) {
    NoMessages(R.drawable.ill_no_messages),
    NoChats(R.drawable.ill_no_chats),
    NoContacts(R.drawable.ill_no_contacts),
    NoResults(R.drawable.ill_no_results),
    Offline(R.drawable.ill_offline),
    Error(R.drawable.ill_error),
    SelectChat(R.drawable.ill_select_chat),
    Welcome(R.drawable.ill_welcome),
    EnterCode(R.drawable.ill_enter_code),
    Password(R.drawable.ill_password),
    Email(R.drawable.ill_email),
    Register(R.drawable.ill_no_contacts),
    Qr(R.drawable.ill_qr),
}

/** Shows [illustration]. It is still until tapped; a tap makes it squash and spring back. */
@Composable
fun IllustrationImage(illustration: Illustration, modifier: Modifier = Modifier, size: Dp = 160.dp) {
    val squash = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Image(
        painter = painterResource(illustration.drawable),
        contentDescription = null,
        modifier = modifier.size(size)
            .graphicsLayer {
                scaleX = squash.value; scaleY = 2f - squash.value
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                scope.launch { squash.animateTo(0.88f, tween(90)); squash.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 260f)) }
            },
    )
}
