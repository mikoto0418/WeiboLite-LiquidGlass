// Adapted from lengroo/pdd-LiquidGlass v1.0.24 (MIT). See NOTICE for changes and shader credits.
package io.github.mikoto0418.weibolitelg;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;

/**
 * The selection droplet, reproducing KernelSU's:
 *
 * <pre>
 * drawBackdrop(
 *     backdrop = combinedBackdrop,          // page + a scaled copy of the tabs
 *     effects = { lens(refractionHeight = 10.dp * progress,
 *                      refractionAmount = 14.dp * progress,
 *                      depthEffect = true, chromaticAberration = 0.5f) },
 *     highlight = { pillHighlight.copy(alpha = progress) },
 *     onDrawSurface = { drawRect(black @ 0.1f, alpha = 1 - progress)
 *                       drawRect(black @ 0.03f * progress) })
 * .innerShadow { InnerShadow(radius = 8.dp * progress, black @ 0.15f, alpha = progress) }
 * </pre>
 *
 * <p>At rest ({@code progress == 0}) the lens vanishes and only the flat 10%
 * wash remains, so this is a plain tinted capsule until touched.
 *
 * <p>The backdrop is the page <em>plus</em> the tab row drawn again at
 * {@code 1 + 0.1 * progress} — KernelSU's {@code CombinedBackdrop} of the page
 * and the (invisible) 1.1×-scaled tab layer. That scaled copy is what makes the
 * icon under the droplet appear enlarged and bent while dragging, and it is why
 * the droplet sits above the real tabs rather than below them.
 */
final class DropletPanel extends View {

    /** KernelSU: refractionHeight = 10.dp * progress, on a 56dp-tall droplet. */
    private static final float REFRACTION_DP = 10f;
    /** KernelSU: refractionAmount = 14.dp * progress, on a 56dp-tall droplet. */
    private static final float AMOUNT_DP = 14f;
    /** KernelSU: chromaticAberration = 0.5f. */
    private static final float ABERRATION = 0.5f;
    /** Slightly wider than the previous ~15% rim, without reaching the centre. */
    private static final float REFRACTION_FRACTION = 0.18f;
    /** Keep the pressed backdrop on the same material as the resting pill. */
    private static final float BACKDROP_SATURATION = 1.5f;
    /**
     * KernelSU: {@code LocalFloatingBottomBarTabScale = lerp(1f, 1.2f, progress)}.
     *
     * <p>Halved here. KernelSU's droplet is 56dp tall around a ~42dp icon-plus-
     * label stack; WeChat's bar is a third shorter (46dp of droplet) while its
     * tabs are just as big, so there is far less room to grow into and a full
     * 1.1× pushes the icon straight through the rim.
     */
    private static final float TAB_ZOOM = 0.1f;

    private static final String LENS_SHADER = ""
            + "uniform shader content;\n"
            + "uniform float2 size;\n"
            + "uniform float2 offset;\n"
            + "uniform float4 cornerRadii;\n"
            + "uniform float refractionHeight;\n"
            + "uniform float refractionAmount;\n"
            + "uniform float depthEffect;\n"
            + "uniform float chromaticAberration;\n"
            + LiquidGlassPanel.SDF_SOURCE
            + "float circleMap(float x) { return 1.0 - sqrt(1.0 - x * x); }\n"
            + "half4 main(float2 coord) {\n"
            + "    float2 halfSize = size * 0.5;\n"
            + "    float2 centeredCoord = (coord + offset) - halfSize;\n"
            + "    float radius = radiusAt(coord, cornerRadii);\n"
            + "    float sd = sdRoundedRect(centeredCoord, halfSize, radius);\n"
            + "    if (-sd >= refractionHeight) { return content.eval(coord); }\n"
            + "    sd = min(sd, 0.0);\n"
            + "    float d = circleMap(1.0 - -sd / refractionHeight) * refractionAmount;\n"
            + "    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));\n"
            + "    float2 grad = normalize(gradSdRoundedRect(centeredCoord, halfSize,"
            + "            gradRadius) + depthEffect * normalize(centeredCoord));\n"
            + "    float2 refractedCoord = coord + d * grad;\n"
            + "    float dispersionIntensity = chromaticAberration"
            + "            * ((centeredCoord.x * centeredCoord.y) / (halfSize.x * halfSize.y));\n"
            + "    float2 dispersedCoord = d * grad * dispersionIntensity;\n"
            + "    half4 color = half4(0.0);\n"
            + "    half4 red = content.eval(refractedCoord + dispersedCoord);\n"
            + "    color.r += red.r / 3.5; color.a += red.a / 7.0;\n"
            + "    half4 orange = content.eval(refractedCoord + dispersedCoord * (2.0 / 3.0));\n"
            + "    color.r += orange.r / 3.5; color.g += orange.g / 7.0; color.a += orange.a / 7.0;\n"
            + "    half4 yellow = content.eval(refractedCoord + dispersedCoord * (1.0 / 3.0));\n"
            + "    color.r += yellow.r / 3.5; color.g += yellow.g / 3.5; color.a += yellow.a / 7.0;\n"
            + "    half4 green = content.eval(refractedCoord);\n"
            + "    color.g += green.g / 3.5; color.a += green.a / 7.0;\n"
            + "    half4 cyan = content.eval(refractedCoord - dispersedCoord * (1.0 / 3.0));\n"
            + "    color.g += cyan.g / 3.5; color.b += cyan.b / 3.0; color.a += cyan.a / 7.0;\n"
            + "    half4 blue = content.eval(refractedCoord - dispersedCoord * (2.0 / 3.0));\n"
            + "    color.b += blue.b / 3.0; color.a += blue.a / 7.0;\n"
            + "    half4 purple = content.eval(refractedCoord - dispersedCoord);\n"
            + "    color.r += purple.r / 7.0; color.b += purple.b / 3.0; color.a += purple.a / 7.0;\n"
            + "    return color;\n"
            + "}\n";

    /**
     * KernelSU: {@code innerShadow { InnerShadow(radius = 8.dp * progress,
     * black @ 0.15f, alpha = progress) }}.
     *
     * <p>An inner shadow falls off smoothly from the rim inwards. Faking it with
     * a plain 8dp-wide stroke gives it a hard inner edge, and that edge lands
     * just inside the 10dp refraction band — which is exactly the seam between
     * the undistorted middle and the bent rim that made the droplet look
     * layered. Reusing the same rounded-rect SDF the lens runs on gives the real
     * gradient.
     */
    private static final String INNER_SHADOW_SHADER = ""
            + "uniform float2 size;\n"
            + "uniform float radius;\n"
            + "uniform float blur;\n"
            + "uniform float alpha;\n"
            + LiquidGlassPanel.SDF_SOURCE
            + "half4 main(float2 coord) {\n"
            + "    float2 halfSize = size * 0.5;\n"
            + "    float sd = sdRoundedRect(coord - halfSize, halfSize, radius);\n"
            + "    float t = 1.0 - smoothstep(0.0, blur, -sd);\n"
            + "    half a = half(alpha * t * t);\n"
            + "    return half4(0.0, 0.0, 0.0, a);\n"
            + "}\n";

    private final WeakReference<ViewGroup> mPagerRef;
    private final WeakReference<ViewGroup> mTabRowRef;
    private final float mDensity;
    private final int mPad;
    private boolean mNight;

    private final RenderNode mNode = new RenderNode("wbDroplet");
    /** Page-only layer, blurred before the clear tab copy is composited over it. */
    private final RenderNode mBackdropNode = new RenderNode("wbDropletBackdrop");
    private RenderEffect mBackdropEffect;
    /**
     * AGSL, so Android 13; null below it, or once a shader has been rejected,
     * and the droplet then stays the plain tinted capsule it is at rest.
     */
    private RuntimeShader mLens;
    private RuntimeShader mInnerShader;

    private final Paint mWash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mPressTint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHighlight = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mInnerShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mClip = new Path();
    private final Paint mPillSurface = new Paint(Paint.ANTI_ALIAS_FLAG);
    // Reused across draws rather than allocated per frame.
    private final int[] mTmp = new int[2];
    private final int[] mSelf = new int[2];
    private final int[] mSrc = new int[2];
    private WeakReference<View> mPillRef = new WeakReference<>(null);

    /** The glass pill, redrawn into the droplet's backdrop as KernelSU does. */
    void setPill(View pill) {
        mPillRef = new WeakReference<>(pill);
    }

    private float mProgress;

    DropletPanel(Context ctx, ViewGroup pager, ViewGroup tabRow,
                 float density, boolean night, int blurDp) {
        super(ctx);
        mPagerRef = new WeakReference<>(pager);
        mTabRowRef = new WeakReference<>(tabRow);
        mDensity = density;
        mPad = Math.round(AMOUNT_DP * density) + Math.round(density * 4f);

        if (Build.VERSION.SDK_INT >= LiquidGlassPanel.LENS_MIN_SDK) {
            try {
                mLens = new RuntimeShader(LENS_SHADER);
                mInnerShader = new RuntimeShader(INNER_SHADOW_SHADER);
                ColorMatrix saturation = new ColorMatrix();
                saturation.setSaturation(BACKDROP_SATURATION);
                RenderEffect saturate = RenderEffect.createColorFilterEffect(
                        new ColorMatrixColorFilter(saturation));
                float blur = blurDp * density;
                mBackdropEffect = RenderEffect.createBlurEffect(
                        blur, blur, saturate, Shader.TileMode.CLAMP);
            } catch (Throwable t) {
                mLens = null;
                android.util.Log.e("WeiboLiteLG", "droplet shader rejected", t);
            }
        }
        setTheme(night);
        mPressTint.setColor(0x08000000);
        mHighlight.setStyle(Paint.Style.STROKE);
        mHighlight.setStrokeWidth(density);
        mHighlight.setColor(0x1FFFFFFF);
        mInnerShadow.setStyle(Paint.Style.FILL);
        setWillNotDraw(false);
    }

    /** Updates the resting wash and lens fallback without stacking a background. */
    void setTheme(boolean night) {
        mNight = night;
        // Same 40% surface-container wash used by LiquidGlassPanel. The old
        // 90% fill hid nearly all of the blur as soon as the droplet appeared.
        mPillSurface.setColor(night ? 0x662C2C2E : 0x66F2F2F7);
        mWash.setColor(night ? 0x1AFFFFFF : 0x1A000000);
        invalidate();
    }

    void setProgress(float p) {
        if (mProgress != p) {
            mProgress = p;
            invalidate();
        }
    }

    /**
     * Re-captures the backdrop. translationX moves the view on the render thread
     * without redrawing it, so without this the refracted content freezes at
     * whatever was underneath when the press began.
     */
    void refresh() {
        if (mProgress > 0.01f) {
            invalidate();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        mClip.reset();
        float r = h * 0.5f;
        mClip.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float radius = h * 0.5f;
        float p = mProgress;

        boolean drewLens = false;
        if (mLens != null && p > 0.01f && canvas.isHardwareAccelerated()) {
            try {
                drewLens = drawLens(canvas, w, h, radius, p);
            } catch (Throwable t) {
                mLens = null;
                android.util.Log.e("WeiboLiteLG", "droplet lens failed", t);
            }
        }

        // When the lens is active these surface tints are already inside its
        // backdrop, below the clear tab copy. The fallback path keeps the same
        // order by repainting the current tab after the tints.
        if (!drewLens) {
            drawSurfaceTints(canvas, 0f, 0f, w, h, radius, p);

        }
        if (p > 0f) {
            mHighlight.setAlpha(Math.round(0x1F * p));
            float half = mHighlight.getStrokeWidth() * 0.5f;
            canvas.drawRoundRect(half, half, w - half, h - half,
                    radius - half, radius - half, mHighlight);

            // InnerShadow(radius = 8dp * progress, black @ 0.15, alpha = progress)
            float inner = 8f * mDensity * p;
            if (inner > 0.5f && mInnerShader != null
                    && canvas.isHardwareAccelerated()) {
                mInnerShader.setFloatUniform("size", w, h);
                mInnerShader.setFloatUniform("radius", radius);
                mInnerShader.setFloatUniform("blur", inner);
                mInnerShader.setFloatUniform("alpha", 0.15f * p);
                mInnerShadow.setShader(mInnerShader);
                mInnerShadow.setAlpha(255);
                canvas.drawRoundRect(0, 0, w, h, radius, radius, mInnerShadow);
            }
        }
    }

    /** Draws the resting wash and press tint below tab content. */
    private void drawSurfaceTints(Canvas canvas, float left, float top,
                                  float right, float bottom, float radius, float p) {
        // A 10% black wash is noticeably heavier than the equivalent white wash,
        // so the light capsule uses half the opacity.
        int restingAlpha = mNight ? 0x1A : 0x0D;
        int washAlpha = Math.round(restingAlpha * (1f - p));
        if (washAlpha > 0) {
            mWash.setAlpha(washAlpha);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, mWash);
        }
        int pressAlpha = Math.round(0x08 * p);
        if (pressAlpha > 0) {
            mPressTint.setAlpha(pressAlpha);
            canvas.drawRoundRect(left, top, right, bottom,
                    radius, radius, mPressTint);
        }
    }

    /** Records the whole droplet-sized page capture before any tabs are added. */
    private void recordBlurredBackdrop(int nw, int nh, int[] self) {
        ViewGroup pager = mPagerRef.get();
        if (pager == null) {
            return;
        }
        mBackdropNode.setPosition(0, 0, nw, nh);
        RecordingCanvas c = mBackdropNode.beginRecording(nw, nh);
        try {
            Backdrop.draw(c, pager, mNight, self[0] - mPad, self[1] - mPad, nw, nh);
        } finally {
            mBackdropNode.endRecording();
        }
        mBackdropNode.setRenderEffect(mBackdropEffect);
    }

    /**
     * Builds the lens input from the already-blurred page, the glass surface,
     * and a clear enlarged copy of the tabs.
     */
    private void paintBackdrop(Canvas c, int nw, int nh, int[] self,
                               float p, float viewScale) {
        ViewGroup tabRow = mTabRowRef.get();
        int[] src = mSrc;
        // Apply the scale compensation while compositing the effected node, not
        // while recording its source. This keeps the 4dp blur at 4dp after the
        // outer droplet scale is applied instead of enlarging the blur radius.
        int pageSave = c.save();
        if (Math.abs(viewScale - 1f) > 0.001f) {
            c.scale(1f / viewScale, 1f / viewScale,
                    nw * 0.5f, nh * 0.5f);
        }
        c.drawRenderNode(mBackdropNode);
        c.restoreToCount(pageSave);

        // The glass wash belongs to the growing droplet itself, so it is not
        // inverse-scaled with the screen-space page and tabs.
        float radius = (nh - mPad * 2) * 0.5f;
        c.drawRoundRect(mPad, mPad, nw - mPad, nh - mPad,
                radius, radius, mPillSurface);

        // Preserve the exact resting material under the original pill. The new
        // blurred page node supplies only the enlarged overflow around it.
        View pill = mPillRef.get();
        if (tabRow != null && ViewGeom.unscaledScreenPos(tabRow, src)) {
            int save = c.save();
            if (Math.abs(viewScale - 1f) > 0.001f) {
                c.scale(1f / viewScale, 1f / viewScale,
                        nw * 0.5f, nh * 0.5f);
            }
            c.translate(mPad - (self[0] - src[0]), mPad - (self[1] - src[1]));
            if (pill instanceof LiquidGlassPanel
                    && ViewGeom.unscaledScreenPos(pill, mTmp)) {
                int ps = c.save();
                c.translate(mTmp[0] - src[0], mTmp[1] - src[1]);
                ((LiquidGlassPanel) pill).drawEmbedded(c);
                c.restoreToCount(ps);
            }
            c.restoreToCount(save);
        }

        // These tints belong to the surface, not to the icon/text. Keeping them
        // below the tab copy removes the press-dark / release-light colour jump.
        drawSurfaceTints(c, mPad, mPad, nw - mPad, nh - mPad, radius, p);

        // The scaled tab layer: KernelSU's tabsBackdrop, drawn at
        // lerp(1, 1.1, progress) so the icon under the droplet reads as
        // enlarged once the lens bends it.
        if (tabRow != null && ViewGeom.unscaledScreenPos(tabRow, src)) {
            int save = c.save();
            // Keep app content in fixed screen space while the droplet itself
            // grows around it.
            if (Math.abs(viewScale - 1f) > 0.001f) {
                c.scale(1f / viewScale, 1f / viewScale,
                        nw * 0.5f, nh * 0.5f);
            }
            c.translate(mPad - (self[0] - src[0]), mPad - (self[1] - src[1]));
            // Each tab scales about its OWN centre, exactly as KernelSU does
            // (graphicsLayer on each tab Column). Scaling the whole row about
            // one point instead shoves distant tabs outward and blows the
            // nearby one up — that is what looked so overdone.
            float scale = 1f + TAB_ZOOM * p;
            // Icons, labels and unread counters are siblings in Weibo's ConstraintLayout.
            // Scale each visible column as one unit, preserving the original badge colours.
            for (int i = 0; i < TabBarBridge.tabCount(tabRow); i++) {
                View icon = TabBarBridge.tabAt(tabRow, i);
                float center = self[0] - src[0] + getWidth() / 2f;
                if (Math.abs(icon.getX() + icon.getWidth() / 2f - center)
                        > (getWidth() * viewScale + icon.getWidth()) / 2f + mPad) continue;
                int ts = c.save();
                c.clipRect(icon.getLeft(), 0, icon.getRight(), tabRow.getHeight());
                c.scale(scale, scale, icon.getX() + icon.getWidth() / 2f, tabRow.getHeight() / 2f);
                tabRow.draw(c);
                c.restoreToCount(ts);
            }
            c.restoreToCount(save);
        }
    }

    private boolean drawLens(Canvas canvas, int w, int h, float radius, float p) {
        ViewGroup pager = mPagerRef.get();
        ViewGroup tabRow = mTabRowRef.get();
        if (pager == null) {
            return false;
        }

        int nw = w + mPad * 2;
        int nh = h + mPad * 2;
        mNode.setPosition(0, 0, nw, nh);

        // getLocationOnScreen() reports the *scaled* position — the droplet is
        // blown up to 78/56 while held — but this canvas is in unscaled local
        // coordinates. Derive the unscaled screen position from an ancestor that
        // never scales, otherwise every sample lands somewhere else entirely.
        int[] self = mSelf;
        if (!ViewGeom.unscaledScreenPos(this, self)) {
            return false;
        }

        float viewScale = ViewGeom.cumulativeScale(this);
        recordBlurredBackdrop(nw, nh, self);

        RecordingCanvas rc = mNode.beginRecording(nw, nh);
        try {
            paintBackdrop(rc, nw, nh, self, p, viewScale);
        } finally {
            mNode.endRecording();
        }

        mLens.setFloatUniform("size", w, h);
        mLens.setFloatUniform("offset", -mPad, -mPad);
        mLens.setFloatUniform("cornerRadii", radius, radius, radius, radius);
        float band = Math.min(REFRACTION_DP * mDensity, h * REFRACTION_FRACTION);
        mLens.setFloatUniform("refractionHeight", band * p);
        mLens.setFloatUniform("refractionAmount", -band * (AMOUNT_DP / REFRACTION_DP) * p);
        // depthEffect adds normalize(centeredCoord) to the gradient, which swings
        // hard near the middle of a droplet this flat and draws a visible ring at
        // the refraction boundary. KernelSU's droplet is far taller, so it never
        // shows there.
        mLens.setFloatUniform("depthEffect", 0f);
        mLens.setFloatUniform("chromaticAberration", ABERRATION);
        mNode.setRenderEffect(
                RenderEffect.createRuntimeShaderEffect(mLens, "content"));

        canvas.save();
        canvas.clipPath(mClip);
        canvas.translate(-mPad, -mPad);
        canvas.drawRenderNode(mNode);
        canvas.restore();
        return true;
    }
}
