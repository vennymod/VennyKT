/*
 * Copyright (C) 2015-2016 Willi Ye <williye97@gmail.com>
 *
 * This file is part of Kernel Adiutor.
 *
 * Kernel Adiutor is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Kernel Adiutor is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Kernel Adiutor.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.venny.kerneltune.activities;

import android.app.KeyguardManager;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.hardware.fingerprint.FingerprintManagerCompat;
import androidx.core.os.CancellationSignal;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.venny.kerneltune.R;
import com.venny.kerneltune.utils.AppSettings;
import com.venny.kerneltune.utils.Utils;
import com.venny.kerneltune.utils.ViewUtils;

import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

/**
 * Created by willi on 27.07.16.
 */
public class SecurityActivity extends BaseActivity {

    public static final String PASSWORD_INTENT = "password";
    private static final String KEY_NAME = "fp_key";
    private static final String SECRET_MESSAGE = "secret_message";

    private TextInputLayout mPasswordInputLayout;
    private TextInputEditText mEditText;
    private View mPasswordWrong;
    private MaterialCardView mFingerprintCard;
    private ImageView mFingerprintIcon;
    private TextView mFingerprintStatusText;

    private FingerprintManagerCompat mFingerprintManagerCompat;
    private Cipher mCipher;
    private FingerprintManagerCompat.CryptoObject mCryptoObject;
    private CancellationSignal mCancellationSignal;
    private boolean mSelfCancelled;
    private boolean mListening;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_security);
        applyAllSystemBarInsets(findViewById(R.id.security_root));

        final String password = Utils.decodeString(getIntent().getStringExtra(PASSWORD_INTENT));
        mPasswordInputLayout = findViewById(R.id.password_input_layout);
        mEditText = findViewById(R.id.edittext);
        mPasswordWrong = findViewById(R.id.password_wrong);
        mFingerprintCard = findViewById(R.id.fingerprint_parent);
        mFingerprintIcon = findViewById(R.id.fingerprint_icon);
        mFingerprintStatusText = findViewById(R.id.fingerprint_status_text);

        mEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                if (editable.toString().equals(password)) {
                    unlock();
                } else {
                    boolean showError = editable.length() > 0;
                    mPasswordWrong.setVisibility(View.GONE);
                    mPasswordInputLayout.setError(showError ? getString(R.string.password_wrong) : null);
                }
            }
        });

        mEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                checkPassword(password);
                return true;
            }
            return false;
        });

        findViewById(R.id.unlock_button).setOnClickListener(v -> checkPassword(password));

        if (AppSettings.isFingerprint(this)) {
            mFingerprintManagerCompat = FingerprintManagerCompat.from(this);
            KeyguardManager keyguardManager = getSystemService(KeyguardManager.class);
            if (mFingerprintManagerCompat.isHardwareDetected()
                    && mFingerprintManagerCompat.hasEnrolledFingerprints()
                    && keyguardManager != null
                    && keyguardManager.isDeviceSecure()) {
                loadFingerprint();
            }
        }
    }

    private void checkPassword(String expected) {
        Editable text = mEditText.getText();
        String entered = text != null ? text.toString() : "";
        if (entered.equals(expected)) {
            unlock();
        } else {
            mPasswordInputLayout.setError(getString(R.string.password_wrong));
        }
    }

    private void unlock() {
        mPasswordWrong.setVisibility(View.GONE);
        mPasswordInputLayout.setError(null);
        setResult(1);
        finish();
    }

    private void loadFingerprint() {
        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            mCipher = Cipher.getInstance(KeyProperties.KEY_ALGORITHM_AES + "/"
                    + KeyProperties.BLOCK_MODE_CBC + "/"
                    + KeyProperties.ENCRYPTION_PADDING_PKCS7);

            keyStore.load(null);
            keyGenerator.init(new KeyGenParameterSpec.Builder(KEY_NAME,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                    .setUserAuthenticationRequired(true)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
                    .build());
            keyGenerator.generateKey();

            SecretKey key = (SecretKey) keyStore.getKey(KEY_NAME, null);
            mCipher.init(Cipher.ENCRYPT_MODE, key);
        } catch (KeyStoreException | NoSuchProviderException | NoSuchAlgorithmException
                | NoSuchPaddingException | UnrecoverableKeyException | InvalidKeyException
                | CertificateException | InvalidAlgorithmParameterException | IOException e) {
            return;
        }

        mCryptoObject = new FingerprintManagerCompat.CryptoObject(mCipher);
        mFingerprintCard.setVisibility(View.VISIBLE);
        mFingerprintCard.setOnClickListener(v -> {
            if (!mListening) {
                startListening();
            }
        });
        setFingerprintState(false, getString(R.string.fingerprint));
    }

    private void setFingerprintState(boolean isError, CharSequence message) {
        int bgColor = ViewUtils.getThemeColor(this, isError
                ? com.google.android.material.R.attr.colorErrorContainer
                : com.google.android.material.R.attr.colorSecondaryContainer);
        int textColor = ViewUtils.getThemeColor(this, isError
                ? com.google.android.material.R.attr.colorOnErrorContainer
                : com.google.android.material.R.attr.colorOnSecondaryContainer);
        int iconTint = ViewUtils.getThemeColor(this, isError
                ? androidx.appcompat.R.attr.colorError
                : androidx.appcompat.R.attr.colorPrimary);

        mFingerprintCard.setCardBackgroundColor(bgColor);
        mFingerprintStatusText.setText(message);
        mFingerprintStatusText.setTextColor(textColor);
        mFingerprintIcon.setImageResource(isError ? R.drawable.ic_cancel : R.drawable.ic_touch);
        mFingerprintIcon.setImageTintList(ColorStateList.valueOf(iconTint));
    }

    private void startListening() {
        if (mFingerprintManagerCompat == null || mCryptoObject == null || mListening) {
            return;
        }
        mListening = true;
        mSelfCancelled = false;
        mCancellationSignal = new CancellationSignal();
        setFingerprintState(false, getString(R.string.fingerprint));
        mFingerprintManagerCompat.authenticate(mCryptoObject, 0, mCancellationSignal,
                new FingerprintManagerCompat.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationError(int errMsgId, CharSequence errString) {
                        mListening = false;
                        if (!mSelfCancelled) {
                            setFingerprintState(true, errString != null && errString.length() > 0
                                    ? errString : getString(R.string.fingerprint));
                        }
                    }

                    @Override
                    public void onAuthenticationHelp(int helpMsgId, CharSequence helpString) {
                        if (helpString != null && helpString.length() > 0) {
                            setFingerprintState(true, helpString);
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        setFingerprintState(true, getString(R.string.password_wrong));
                    }

                    @Override
                    public void onAuthenticationSucceeded(
                            FingerprintManagerCompat.AuthenticationResult result) {
                        mListening = false;
                        try {
                            mCipher.doFinal(SECRET_MESSAGE.getBytes());
                            unlock();
                        } catch (IllegalBlockSizeException | BadPaddingException e) {
                            setFingerprintState(true, getString(R.string.fingerprint));
                        }
                    }
                }, null);
    }

    private void stopListening() {
        if (mCancellationSignal != null) {
            mSelfCancelled = true;
            mCancellationSignal.cancel();
            mCancellationSignal = null;
            mListening = false;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mCryptoObject != null) {
            startListening();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        stopListening();
    }
}
