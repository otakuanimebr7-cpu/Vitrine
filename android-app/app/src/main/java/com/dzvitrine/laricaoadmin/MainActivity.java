package com.dzvitrine.laricaoadmin;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.view.View;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.webkit.WebSettings;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Toast;
import android.text.InputType;
import android.util.Base64;

import java.security.SecureRandom;
import java.security.MessageDigest;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class MainActivity extends Activity {

    private static final int CODIGO_ARQUIVO = 1001;
    private static final String URL_ADMIN =
        "https://otakuanimebr7-cpu.github.io/Vitrine/admin.html";

    private ValueCallback<Uri[]> retornoArquivo;
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String senhaSalva = getPreferences(0).getString("hash", null);

        if (senhaSalva == null) {
            telaSenha(true);
        } else {
            telaSenha(false);
        }
    }

    private void telaSenha(boolean criar) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(32, 32, 32, 32);
        layout.setBackgroundColor(Color.rgb(8, 8, 8));

        TextView titulo = new TextView(this);
        titulo.setText("LARICÃO ADMIN");
        titulo.setTextColor(Color.rgb(237, 16, 27));
        titulo.setTextSize(28);
        titulo.setGravity(Gravity.CENTER);
        titulo.setPadding(0, 0, 0, 25);
        layout.addView(titulo);

        TextView descricao = new TextView(this);
        descricao.setText(criar ?
            "Crie uma senha para proteger seu aplicativo" :
            "Digite sua senha para entrar");
        descricao.setTextColor(Color.WHITE);
        descricao.setTextSize(16);
        descricao.setGravity(Gravity.CENTER);
        descricao.setPadding(0, 0, 0, 20);
        layout.addView(descricao);

        EditText campo = new EditText(this);
        campo.setHint("Senha");
        campo.setHintTextColor(Color.GRAY);
        campo.setTextColor(Color.WHITE);
        campo.setInputType(InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD);
        campo.setSingleLine(true);
        campo.setPadding(20, 15, 20, 15);
        campo.setBackgroundColor(Color.rgb(35, 35, 35));
        layout.addView(campo);

        Button entrar = new Button(this);
        entrar.setText(criar ? "CRIAR SENHA" : "ENTRAR");
        entrar.setTextColor(Color.WHITE);
        entrar.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(237, 16, 27)
            )
        );

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );
        params.topMargin = 25;
        layout.addView(entrar, params);

        entrar.setOnClickListener(v -> {
            String senha = campo.getText().toString();

            if (senha.length() < 6) {
                Toast.makeText(this,
                    "A senha precisa ter pelo menos 6 caracteres",
                    Toast.LENGTH_LONG).show();
                return;
            }

            try {
                if (criar) {
                    byte[] salt = new byte[16];
                    new SecureRandom().nextBytes(salt);

                    String hash = gerarHash(senha, salt);

                    getPreferences(0).edit()
                        .putString("salt", Base64.encodeToString(
                            salt, Base64.NO_WRAP))
                        .putString("hash", hash)
                        .apply();

                    Toast.makeText(this,
                        "Senha criada com sucesso!",
                        Toast.LENGTH_SHORT).show();

                    abrirPainel();

                } else {
                    String saltSalvo = getPreferences(0)
                        .getString("salt", "");

                    String hashSalvo = getPreferences(0)
                        .getString("hash", "");

                    byte[] salt = Base64.decode(
                        saltSalvo, Base64.NO_WRAP);

                    String hashDigitado = gerarHash(senha, salt);

                    if (MessageDigest.isEqual(
                        hashDigitado.getBytes("UTF-8"),
                        hashSalvo.getBytes("UTF-8"))) {
                        abrirPainel();
                    } else {
                        Toast.makeText(this,
                            "Senha incorreta!",
                            Toast.LENGTH_SHORT).show();
                    }
                }
            } catch (Exception e) {
                Toast.makeText(this,
                    "Erro ao verificar senha",
                    Toast.LENGTH_LONG).show();
            }
        });

        setContentView(layout);
    }

    private String gerarHash(String senha, byte[] salt)
        throws Exception {

        PBEKeySpec spec = new PBEKeySpec(
            senha.toCharArray(), salt, 80000, 256);

        SecretKeyFactory factory =
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");

        byte[] resultado = factory.generateSecret(spec).getEncoded();
        spec.clearPassword();

        return Base64.encodeToString(resultado, Base64.NO_WRAP);
    }

    private void abrirPainel() {
        webView = new WebView(this);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);

        webView.setWebViewClient(new WebViewClient());

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> filePathCallback,
                FileChooserParams fileChooserParams) {

                if (retornoArquivo != null) {
                    retornoArquivo.onReceiveValue(null);
                }

                retornoArquivo = filePathCallback;

                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("image/*");

                try {
                    startActivityForResult(
                        Intent.createChooser(intent, "Escolher foto"),
                        CODIGO_ARQUIVO
                    );
                } catch (Exception e) {
                    retornoArquivo = null;
                    Toast.makeText(MainActivity.this,
                        "Não foi possível abrir as fotos",
                        Toast.LENGTH_LONG).show();
                    return false;
                }

                return true;
            }
        });

        setContentView(webView);
        webView.loadUrl(URL_ADMIN);
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == CODIGO_ARQUIVO) {
            if (retornoArquivo != null) {
                Uri[] resultados = null;

                if (resultCode == Activity.RESULT_OK && data != null) {
                    Uri selecionado = data.getData();

                    if (selecionado != null) {
                        resultados = new Uri[]{selecionado};
                    }
                }

                retornoArquivo.onReceiveValue(resultados);
                retornoArquivo = null;
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
