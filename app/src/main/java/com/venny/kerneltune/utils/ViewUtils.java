package com.venny.kerneltune.utils;

import android.content.Context;
import android.content.DialogInterface;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.venny.kerneltune.R;
import com.venny.kerneltune.views.dialog.Dialog;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ViewUtils {

    private static final int IMAGE_CACHE_MAX_BYTES = 4 * 1024 * 1024;
    private static final LruCache<String, Bitmap> sImageCache = new LruCache<String, Bitmap>(IMAGE_CACHE_MAX_BYTES) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };
    private static final ExecutorService sImageExecutor = Executors.newFixedThreadPool(2);
    private static final Handler sMainHandler = new Handler(Looper.getMainLooper());

    @ColorInt
    public static int getThemeColor(Context context, @AttrRes int attr) {
        return MaterialColors.getColor(context, attr, 0);
    }

    @ColorInt
    public static int getTextSecondaryColor(Context context) {
        int fallback = MaterialColors.getColor(context, android.R.attr.textColorSecondary, 0);
        return MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurfaceVariant, fallback);
    }

    public static Drawable getSelectableBackground(Context context) {
        TypedArray typedArray = context.obtainStyledAttributes(new int[]{R.attr.selectableItemBackground});
        Drawable drawable = typedArray.getDrawable(0);
        typedArray.recycle();
        return drawable;
    }

    public static void showDialog(FragmentManager manager, DialogFragment fragment) {
        FragmentTransaction ft = manager.beginTransaction();
        fragment.show(ft, "dialog");
    }

    public static void dismissDialog(FragmentManager manager) {
        Fragment fragment = manager.findFragmentByTag("dialog");
        if (fragment instanceof DialogFragment) {
            ((DialogFragment) fragment).dismiss();
        }
    }

    public static float getActionBarSize(Context context) {
        TypedArray typedArray = context.obtainStyledAttributes(new int[]{R.attr.actionBarSize});
        float size = typedArray.getDimension(0, 0);
        typedArray.recycle();
        return size;
    }

    @ColorInt
    public static int getColorPrimaryColor(Context context) {
        return MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, 0);
    }

    @ColorInt
    public static int getColorPrimaryDarkColor(Context context) {
        int primary = getColorPrimaryColor(context);
        return MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimaryDark, primary);
    }

    @ColorInt
    public static int getColorSecondaryColor(Context context) {
        int accentFallback = MaterialColors.getColor(context, androidx.appcompat.R.attr.colorAccent, 0);
        return MaterialColors.getColor(context, com.google.android.material.R.attr.colorSecondary, accentFallback);
    }

    @ColorInt
    public static int getThemeAccentColor(Context context) {
        return getColorSecondaryColor(context);
    }

    public static MaterialAlertDialogBuilder materialDialog(Context context) {
        return new MaterialAlertDialogBuilder(context);
    }

    public static MaterialAlertDialogBuilder materialConfirmDialog(
            Context context,
            CharSequence title,
            CharSequence message,
            CharSequence positiveText,
            DialogInterface.OnClickListener positiveListener) {
        return new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(positiveText, positiveListener);
    }

    public interface OnDialogEditTextListener {
        void onClick(String text);
    }

    public interface onDialogEditTextsListener {
        void onClick(String text, String text2);
    }

    public static Dialog dialogDonate(final Context context) {
        return new Dialog(context).setTitle(context.getString(R.string.donate))
                .setMessage(context.getString(R.string.donate_summary))
                .setNegativeButton(context.getString(R.string.donate_nope), (dialog, which) -> {
                })
                .setPositiveButton(context.getString(R.string.donate_yes), (dialog, which)
                        -> Utils.launchUrl("https://play.google.com/store/apps/details?id=com.grarak.kerneladiutordonate", context));
    }

    private static TextInputLayout createOutlinedTextInputLayout(Context context, String hint) {
        TextInputLayout inputLayout = new TextInputLayout(context, null,
                com.google.android.material.R.attr.textInputOutlinedStyle);
        inputLayout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        float cornerRadius = context.getResources().getDimension(R.dimen.venny_radius_small);
        inputLayout.setBoxCornerRadii(cornerRadius, cornerRadius, cornerRadius, cornerRadius);
        inputLayout.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (hint != null) {
            inputLayout.setHint(hint);
        }
        return inputLayout;
    }

    public static Dialog dialogEditTexts(String text, String text2, String hint, String hint2,
                                         final DialogInterface.OnClickListener negativeListener,
                                         final onDialogEditTextsListener onDialogEditTextListener,
                                         Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) context.getResources().getDimension(R.dimen.dialog_padding);
        layout.setPadding(padding, padding, padding, padding);

        TextInputLayout inputLayout = createOutlinedTextInputLayout(context, hint);
        final TextInputEditText editText = new TextInputEditText(inputLayout.getContext());
        editText.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (text != null) {
            editText.append(text);
        }
        editText.setSingleLine(true);
        inputLayout.addView(editText);

        TextInputLayout inputLayout2 = createOutlinedTextInputLayout(context, hint2);
        LinearLayout.LayoutParams lp2 = (LinearLayout.LayoutParams) inputLayout2.getLayoutParams();
        lp2.topMargin = context.getResources().getDimensionPixelSize(R.dimen.venny_space_md);
        final TextInputEditText editText2 = new TextInputEditText(inputLayout2.getContext());
        editText2.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (text2 != null) {
            editText2.setText(text2);
        }
        editText2.setSingleLine(true);
        inputLayout2.addView(editText2);

        layout.addView(inputLayout);
        layout.addView(inputLayout2);

        Dialog dialog = new Dialog(context).setView(layout);
        if (negativeListener != null) {
            dialog.setNegativeButton(context.getString(R.string.cancel), negativeListener);
        }
        if (onDialogEditTextListener != null) {
            dialog
                    .setPositiveButton(context.getString(R.string.ok), (dialog1, which)
                            -> onDialogEditTextListener.onClick(
                            editText.getText().toString(), editText2.getText().toString()))
                    .setOnDismissListener(dialog1 -> {
                        if (negativeListener != null) {
                            negativeListener.onClick(dialog1, 0);
                        }
                    });
        }
        return dialog;
    }

    public static Dialog dialogEditText(String text, final DialogInterface.OnClickListener negativeListener,
                                        final OnDialogEditTextListener onDialogEditTextListener,
                                        Context context) {
        return dialogEditText(text, negativeListener, onDialogEditTextListener, -1, context);
    }

    public static Dialog dialogEditText(String text, final DialogInterface.OnClickListener negativeListener,
                                        final OnDialogEditTextListener onDialogEditTextListener, int inputType,
                                        Context context) {
        LinearLayout layout = new LinearLayout(context);
        int padding = (int) context.getResources().getDimension(R.dimen.dialog_padding);
        layout.setPadding(padding, padding, padding, padding);

        TextInputLayout inputLayout = createOutlinedTextInputLayout(context, null);
        final TextInputEditText editText = new TextInputEditText(inputLayout.getContext());
        editText.setGravity(Gravity.CENTER);
        editText.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (text != null) {
            editText.append(text);
        }
        editText.setSingleLine(true);
        if (inputType >= 0) {
            editText.setInputType(inputType);
        }
        inputLayout.addView(editText);

        layout.addView(inputLayout);

        Dialog dialog = new Dialog(context).setView(layout);
        if (negativeListener != null) {
            dialog.setNegativeButton(context.getString(R.string.cancel), negativeListener);
        }
        if (onDialogEditTextListener != null) {
            dialog.setPositiveButton(context.getString(R.string.ok), (dialog1, which)
                            -> onDialogEditTextListener.onClick(editText.getText().toString()))
                    .setOnDismissListener(dialog1 -> {
                        if (negativeListener != null) {
                            negativeListener.onClick(dialog1, 0);
                        }
                    });
        }
        return dialog;
    }

    public static Dialog dialogBuilder(CharSequence message, DialogInterface.OnClickListener negativeListener,
                                       DialogInterface.OnClickListener positiveListener,
                                       DialogInterface.OnDismissListener dismissListener, Context context) {
        Dialog dialog = new Dialog(context).setMessage(message);
        if (negativeListener != null) {
            dialog.setNegativeButton(context.getString(R.string.cancel), negativeListener);
        }
        if (positiveListener != null) {
            dialog.setPositiveButton(context.getString(R.string.ok), positiveListener);
        }
        if (dismissListener != null) {
            dialog.setOnDismissListener(dismissListener);
        }
        return dialog;
    }

    public static void loadImagefromUrl(String url, ImageView imageView) {
        if (url == null || url.isEmpty()) {
            return;
        }
        imageView.setTag(url);
        Bitmap cached = sImageCache.get(url);
        if (cached != null) {
            imageView.setImageBitmap(cached);
            return;
        }
        WeakReference<ImageView> imageRef = new WeakReference<>(imageView);
        sImageExecutor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setConnectTimeout(10_000);
                connection.setReadTimeout(10_000);
                connection.setInstanceFollowRedirects(true);
                try (InputStream stream = connection.getInputStream()) {
                    Bitmap bitmap = BitmapFactory.decodeStream(stream);
                    if (bitmap != null) {
                        sImageCache.put(url, bitmap);
                        sMainHandler.post(() -> {
                            ImageView target = imageRef.get();
                            if (target != null && url.equals(target.getTag())) {
                                target.setImageBitmap(bitmap);
                            }
                        });
                    }
                }
            } catch (IOException ignored) {
                // Ignore failed or offline image loads.
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    public static Bitmap scaleDownBitmap(Bitmap bitmap, int maxWidth, int maxHeight) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        int newWidth = width;
        int newHeight = height;

        if (maxWidth != 0 && newWidth > maxWidth) {
            newHeight = Math.round((float) maxWidth / newWidth * newHeight);
            newWidth = maxWidth;
        }

        if (maxHeight != 0 && newHeight > maxHeight) {
            newWidth = Math.round((float) maxHeight / newHeight * newWidth);
            newHeight = maxHeight;
        }

        return width != newWidth || height != newHeight ? resizeBitmap(bitmap, newWidth, newHeight) : bitmap;
    }

    private static Bitmap resizeBitmap(Bitmap bitmap, int newWidth, int newHeight) {
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, false);
    }
}
