package com.example.ui.components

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CampusPresets
import com.example.data.model.Formatters
import com.example.data.model.MarketplaceListing
import com.example.ui.theme.LocalCampusColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun categoryIconFor(iconKey: String): ImageVector = when (iconKey) {
  "menu_book" -> Icons.AutoMirrored.Filled.MenuBook
  "laptop" -> Icons.Default.Laptop
  "architecture" -> Icons.Default.Architecture
  "calculate" -> Icons.Default.Calculate
  "pedal_bike" -> Icons.Default.PedalBike
  "bed" -> Icons.Default.Bed
  "checkroom" -> Icons.Default.Checkroom
  "sports_cricket" -> Icons.Default.SportsCricket
  else -> Icons.Default.Category
}

fun categoryIconForName(categoryName: String): ImageVector {
  val match = CampusPresets.defaultCategories.firstOrNull {
    it.name.equals(categoryName, ignoreCase = true)
  }
  return if (match != null) {
    categoryIconFor(match.iconKey)
  } else {
    val lower = categoryName.lowercase()
    when {
      "book" in lower || "note" in lower -> Icons.AutoMirrored.Filled.MenuBook
      "calc" in lower -> Icons.Default.Calculate
      "laptop" in lower || "electr" in lower || "gaming" in lower -> Icons.Default.Laptop
      "cycle" in lower -> Icons.Default.PedalBike
      "hostel" in lower -> Icons.Default.Bed
      "sport" in lower -> Icons.Default.SportsCricket
      else -> Icons.Default.Category
    }
  }
}

@Composable
fun CampusLoopLogo(
  modifier: Modifier = Modifier,
  showTagline: Boolean = false,
) {
  val campusColors = LocalCampusColors.current
  val primaryColor = MaterialTheme.colorScheme.primary
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Canvas(modifier = Modifier.size(30.dp)) {
      val s = size.minDimension
      val strokeWidth = s * 0.145f
      // Interlocking chain-loop emblem matching CampusLoop branding
      withTransform({ rotate(-38f, pivot = Offset(s * 0.5f, s * 0.5f)) }) {
        drawArc(
          color = primaryColor,
          startAngle = 35f,
          sweepAngle = 295f,
          useCenter = false,
          topLeft = Offset(s * 0.08f, s * 0.27f),
          size = Size(s * 0.52f, s * 0.46f),
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawArc(
          color = campusColors.emeraldAction,
          startAngle = 215f,
          sweepAngle = 295f,
          useCenter = false,
          topLeft = Offset(s * 0.40f, s * 0.27f),
          size = Size(s * 0.52f, s * 0.46f),
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Column {
      Text(
        text = "CampusLoop",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = primaryColor,
      )
      if (showTagline) {
        Text(
          text = stringResource(R.string.tagline),
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun HeroBannerArtworkCanvas(modifier: Modifier = Modifier) {
  val campusColors = LocalCampusColors.current
  val blossomPink = campusColors.sakuraSoftPink
  val blossomLight = campusColors.sakuraLightBlush
  val branchBark = Color(0xFF47302A)
  val mintGlow = campusColors.mintHighlight

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height

    // Soft ambient radial glow on right
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(mintGlow.copy(alpha = 0.18f), Color.Transparent),
        center = Offset(w * 0.80f, h * 0.54f),
        radius = w * 0.45f,
      ),
      radius = w * 0.45f,
      center = Offset(w * 0.80f, h * 0.54f),
    )

    // Subtle botanical sakura branch sweeping across the top-right corner of the banner
    val branch = Path().apply {
      moveTo(w * 1.02f, h * 0.08f)
      cubicTo(w * 0.88f, h * 0.14f, w * 0.78f, h * 0.24f, w * 0.68f, h * 0.34f)
    }
    drawPath(branch, color = branchBark, style = Stroke(width = 5.5f, cap = StrokeCap.Round))
    val subBranch = Path().apply {
      moveTo(w * 0.86f, h * 0.18f)
      cubicTo(w * 0.82f, h * 0.26f, w * 0.78f, h * 0.32f, w * 0.74f, h * 0.40f)
    }
    drawPath(subBranch, color = branchBark, style = Stroke(width = 3.5f, cap = StrokeCap.Round))

    val blossomCenters = listOf(
      Triple(0.95f, 0.12f, 14f),
      Triple(0.87f, 0.19f, 12f),
      Triple(0.80f, 0.25f, 11f),
      Triple(0.73f, 0.32f, 10f),
      Triple(0.76f, 0.38f, 9f),
      Triple(0.91f, 0.28f, 11f),
      Triple(0.97f, 0.23f, 10f),
    )
    blossomCenters.forEachIndexed { idx, (xf, yf, r) ->
      val center = Offset(w * xf, h * yf)
      val petalColor = if (idx % 2 == 0) blossomLight else blossomPink
      for (p in 0 until 5) {
        val ang = (p * 72.0 + idx * 14.0) * PI / 180.0
        val petalOffset = Offset(
          center.x + (cos(ang) * r * 0.55f).toFloat(),
          center.y + (sin(ang) * r * 0.55f).toFloat(),
        )
        drawCircle(color = petalColor.copy(alpha = 0.94f), radius = r * 0.48f, center = petalOffset)
      }
      drawCircle(color = campusColors.sakuraDeepPetal, radius = r * 0.22f, center = center)
    }

    // Minimalist floating petals in banner air
    listOf(Offset(w * 0.64f, h * 0.46f), Offset(w * 0.88f, h * 0.48f), Offset(w * 0.72f, h * 0.64f))
      .forEach { pos ->
        withTransform({ translate(pos.x, pos.y); rotate(-25f) }) {
          drawOval(color = blossomPink.copy(alpha = 0.75f), topLeft = Offset(-5f, -3f), size = Size(10f, 6f))
        }
      }
  }
}

@Composable
fun CompactHomeListingCard(
  item: MarketplaceListing,
  onClick: () -> Unit,
  onWishlistClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val campusColors = LocalCampusColors.current
  val sellerLabel = remember(item.seller) {
    val first = item.seller?.fullName?.substringBefore(" ")?.ifBlank { "Student" } ?: "Student"
    val yr = item.seller?.academicYear?.takeIf { it.isNotBlank() }
    if (yr != null) "$first ($yr)" else first
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("listing_card_${item.listing.id}")
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Row(verticalAlignment = Alignment.Top) {
        Box(
          modifier = Modifier
            .size(58.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
          contentAlignment = Alignment.Center,
        ) {
          val imageUrl = item.primaryImageUrl
          if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
              model = imageUrl,
              contentDescription = item.listing.title,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
            )
          } else {
            Icon(
              imageVector = categoryIconForName(item.listing.categoryName),
              contentDescription = item.listing.categoryName,
              tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
              modifier = Modifier.size(26.dp),
            )
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.listing.title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(3.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = Formatters.formatInr(item.listing.sellingPrice),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
              color = MaterialTheme.colorScheme.primary,
            )
            item.listing.originalPrice?.let { orig ->
              if (orig > item.listing.sellingPrice) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = Formatters.formatInr(orig),
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                  textDecoration = TextDecoration.LineThrough,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = campusColors.mintContainer,
          ) {
            Text(
              text = item.listing.condition,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = sellerLabel,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onWishlistClick)
            .testTag("wishlist_btn_${item.listing.id}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (item.isWishlisted) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (item.isWishlisted) "Remove from wishlist" else "Save to wishlist",
            tint = if (item.isWishlisted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
fun VerifiedStudentBadge(modifier: Modifier = Modifier, compact: Boolean = false) {
  val campusColors = LocalCampusColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = campusColors.mintContainer,
    border = BorderStroke(1.dp, campusColors.mintHighlight),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Default.Verified,
        contentDescription = "Verified college student",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(13.dp),
      )
      if (!compact) {
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Verified",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
fun OnlineStatusDot(isOnline: Boolean, modifier: Modifier = Modifier) {
  val campusColors = LocalCampusColors.current
  Box(
    modifier = modifier
      .size(10.dp)
      .clip(CircleShape)
      .background(if (isOnline) campusColors.mintHighlight else MaterialTheme.colorScheme.outlineVariant)
      .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
  )
}

@Composable
fun StudentAvatar(
  name: String,
  avatarUrl: String?,
  sizeDp: Int = 36,
  isOnline: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val initials = name
    .split(" ")
    .filter { it.isNotBlank() }
    .take(2)
    .joinToString("") { it.first().uppercaseChar().toString() }
    .ifBlank { "S" }

  Box(modifier = modifier.size(sizeDp.dp)) {
    if (!avatarUrl.isNullOrBlank()) {
      AsyncImage(
        model = avatarUrl,
        contentDescription = "$name profile picture",
        modifier = Modifier.fillMaxSize().clip(CircleShape),
        contentScale = ContentScale.Crop,
      )
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape)
          .background(LocalCampusColors.current.sandContainer),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = initials,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
      }
    }
    if (isOnline) {
      OnlineStatusDot(
        isOnline = true,
        modifier = Modifier.align(Alignment.BottomEnd),
      )
    }
  }
}

@Composable
fun ListingModeBadge(isAuction: Boolean, modifier: Modifier = Modifier) {
  val campusColors = LocalCampusColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = if (isAuction) campusColors.sandContainer else campusColors.mintContainer,
    border = BorderStroke(1.dp, if (isAuction) campusColors.oliveAccent else campusColors.mintHighlight),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = if (isAuction) Icons.Default.Gavel else Icons.Default.Storefront,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(11.dp),
      )
      Spacer(modifier = Modifier.width(3.dp))
      Text(
        text = if (isAuction) "Auction" else "Fixed",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun ListingCard(
  item: MarketplaceListing,
  onClick: () -> Unit,
  onWishlistClick: () -> Unit,
  modifier: Modifier = Modifier,
  showStatusPill: Boolean = false,
) {
  val campusColors = LocalCampusColors.current
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("listing_card_${item.listing.id}")
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1.22f)
          .background(MaterialTheme.colorScheme.surfaceVariant),
      ) {
        val imageUrl = item.primaryImageUrl
        if (!imageUrl.isNullOrBlank()) {
          AsyncImage(
            model = imageUrl,
            contentDescription = item.listing.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.linearGradient(
                  listOf(campusColors.sandContainer, campusColors.mintContainer)
                )
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = categoryIconForName(item.listing.categoryName),
              contentDescription = item.listing.categoryName,
              tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
              modifier = Modifier.size(38.dp),
            )
          }
        }

        // Condition / Status / Auction chip top-left
        Row(
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
          ) {
            Text(
              text = if (showStatusPill && item.listing.status != "active") {
                item.listing.status.uppercase()
              } else {
                item.listing.condition
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          if (item.isAuctionListing) {
            ListingModeBadge(isAuction = true)
          } else {
            item.discountPercent?.let { pct ->
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = campusColors.mintHighlight,
              ) {
                Text(
                  text = "-$pct%",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                )
              }
            }
          }
        }

        // Wishlist button top-right (48dp touch target)
        IconButton(
          onClick = onWishlistClick,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(2.dp)
            .minimumInteractiveComponentSize()
            .testTag("wishlist_btn_${item.listing.id}"),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (item.isWishlisted) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = if (item.isWishlisted) "Remove from wishlist" else "Save to wishlist",
              tint = if (item.isWishlisted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Column(modifier = Modifier.padding(12.dp)) {
        Text(
          text = item.listing.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = Formatters.formatInr(item.listing.sellingPrice),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          item.listing.originalPrice?.let { orig ->
            if (orig > item.listing.sellingPrice) {
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = Formatters.formatInr(orig),
                style = MaterialTheme.typography.bodySmall,
                textDecoration = TextDecoration.LineThrough,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          StudentAvatar(
            name = item.seller?.fullName ?: "Student",
            avatarUrl = item.seller?.avatarUrl,
            sizeDp = 22,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = item.seller?.fullName ?: item.listing.collegeName.ifBlank { "Campus Seller" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (item.seller?.isVerified == true) {
            Spacer(modifier = Modifier.width(4.dp))
            VerifiedStudentBadge(compact = true)
          }
        }
      }
    }
  }
}

@Composable
fun EmojiQuickBar(
  onEmojiSelected: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    modifier = modifier.fillMaxWidth(),
  ) {
    LazyRow(
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(CampusPresets.quickEmojis) { emoji ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surface,
          modifier = Modifier
            .clickable { onEmojiSelected(emoji) }
            .minimumInteractiveComponentSize(),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(text = emoji, style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    }
  }
}

@Composable
fun ReplyPreviewBar(
  senderName: String,
  previewText: String,
  onClear: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val campusColors = LocalCampusColors.current
  Surface(
    color = campusColors.sandContainer,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .width(3.dp)
          .height(28.dp)
          .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text("Replying to $senderName", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(previewText, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      IconButton(onClick = onClear, modifier = Modifier.size(32.dp)) {
        Icon(Icons.Default.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
      }
    }
  }
}

@Composable
fun ProductSharePreviewCard(
  title: String,
  price: Double,
  imageUrl: String?,
  onViewListingClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val campusColors = LocalCampusColors.current
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, campusColors.mintHighlight),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (!imageUrl.isNullOrBlank()) {
        AsyncImage(
          model = imageUrl,
          contentDescription = title,
          modifier = Modifier.size(58.dp).clip(RoundedCornerShape(10.dp)),
          contentScale = ContentScale.Crop,
        )
      } else {
        Box(
          modifier = Modifier
            .size(58.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(campusColors.sandContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(2.dp))
        Text(Formatters.formatInr(price), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      }
      Spacer(modifier = Modifier.width(8.dp))
      Button(
        onClick = onViewListingClick,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      ) {
        Text("View Listing", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@Composable
fun ReportContentDialog(
  title: String,
  defaultReason: String,
  onDismiss: () -> Unit,
  onSubmit: (reason: String, details: String) -> Unit,
) {
  var reason by remember { mutableStateOf(defaultReason) }
  var details by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, singleLine = true)
        OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Additional details") }, minLines = 2)
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(reason.ifBlank { defaultReason }, details) },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
      ) {
        Text("Submit Report")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun ListingSkeletonCard(modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "skeleton")
  val alpha by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.75f,
    animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
    label = "skeletonAlpha",
  )
  val tint = MaterialTheme.colorScheme.outline.copy(alpha = alpha)

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1.22f)
          .background(tint),
      )
      Column(modifier = Modifier.padding(12.dp)) {
        Box(
          modifier = Modifier
            .fillMaxWidth(0.85f)
            .height(16.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(tint),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth(0.45f)
            .height(18.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(tint),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth(0.65f)
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(tint),
        )
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  title: String,
  subtitle: String,
  ctaLabel: String? = null,
  onCtaClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_listings),
        contentDescription = stringResource(R.string.cd_empty_listings),
        modifier = Modifier
          .height(130.dp)
          .clip(RoundedCornerShape(14.dp)),
        contentScale = ContentScale.Crop,
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (ctaLabel != null && onCtaClick != null) {
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = onCtaClick,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(ctaLabel)
        }
      }
    }
  }
}

@Composable
fun CampusSafetyBanner(modifier: Modifier = Modifier) {
  val campusColors = LocalCampusColors.current
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = campusColors.sandContainer),
    border = BorderStroke(1.dp, campusColors.sandAccent),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_safe_meetup),
        contentDescription = stringResource(R.string.cd_safe_meetup),
        modifier = Modifier
          .size(64.dp)
          .clip(RoundedCornerShape(12.dp)),
        contentScale = ContentScale.Crop,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Safe Campus Meetup",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Always inspect items and exchange in public campus spots like the Central Library, Main Canteen, or Academic Block during daytime.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
fun SupabaseSetupBanner(modifier: Modifier = Modifier) {
  val campusColors = LocalCampusColors.current
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = campusColors.mintContainer),
    border = BorderStroke(1.dp, campusColors.mintHighlight),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = "Connect Your Supabase Project",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Set NEXT_PUBLIC_SUPABASE_URL (or SUPABASE_URL) and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY (or SUPABASE_ANON_KEY) in the AI Studio Secrets panel, then run supabase/schema.sql in your Supabase SQL Editor.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
