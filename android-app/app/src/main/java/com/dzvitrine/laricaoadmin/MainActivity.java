
cat > android-app/app/src/main/java/com/dzvitrine/laricaoadmin/MainActivity.java <<'EOF'
package com.dzvitrine.laricaoadmin;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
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

    private static final String PAINEL =
        "https://otakuanimebr7-cpu.github.io/Vitrine/admin.html";

    private static final int CODIGO_ARQUIVO = 1001;

    private SharedPreferences preferencias;
    private WebView webView;
    private ValueCallback<Uri[]> retornoArquivo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferencias = getSharedPreferences("seguranca", MODE_PRIVATE);
        mostrarTelaSenha();
    }

    private String gerarHash(String senha, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(
            senha.toCharArray(), salt, 120000, 256
        );
        SecretKeyFactory factory =
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
        byte[] resultado = factory.generateSecret(spec).getEncoded();
        spec.clearPassword();
        return Base64.encodeToString(resultado, Base64.NO_WRAP);
    }

    private void cadastrarSenha(String senha) throws Exception {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String hash = gerarHash(senha, salt);

        preferencias.edit()
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("hash", hash)
            .apply();
    }

    private boolean conferirSenha(String senha) throws Exception {
        String saltSalvo = preferencias.getString("salt", null);
        String hashSalvo = preferencias.getString("hash", null);

        if (saltSalvo == null || hashSalvo == null) return false;

        byte[] salt = Base64.decode(saltSalvo, Base64.NO_WRAP);
        String hashDigitado = gerarHash(senha, salt);

        return MessageDigest.isEqual(
            hashDigitado.getBytes("UTF-8"),
            hashSalvo.getBytes("UTF-8")
        );
    }

    private void mostrarTelaSenha() {
        boolean primeiraVez = !preferencias.contains("hash");

        LinearLayout tela = new LinearLayout(this);
        tela.setOrientation(LinearLayout.VERTICAL);
        tela.setGravity(Gravity.CENTER);
        tela.setPadding(32, 32, 32, 32);
        tela.setBackgroundColor(Color.rgb(8, 8, 8));

        TextView logo = new TextView(this);
        logo.setText("LARICÃO ADMIN");
        logo.setTextColor(Color.rgb(255, 202, 5));
        logo.setTextSize(27);
        logo.setTypeface(null, Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);

        TextView titulo = new TextView(this);
        titulo.setText(primeiraVez ?
            "Crie sua senha de acesso" : "Acesso protegido");
        titulo.setTextColor(Color.WHITE);
        titulo.setTextSize(20);
        titulo.setGravity(Gravity.CENTER);
        titulo.setPadding(0, 25, 0, 12);

        TextView descricao = new TextView(this);
        descricao.setText(primeiraVez ?
            "Cadastre uma senha para proteger o painel." :
            "Digite sua senha para continuar.");
        descricao.setTextColor(Color.LTGRAY);
        descricao.setTextSize(14);
        descricao.setGravity(Gravity.CENTER);
        descricao.setPadding(0, 0, 0, 24);

        EditText campoSenha = new EditText(this);
        campoSenha.setSingleLine(true);
        campoSenha.setHint("Senha de acesso");
        campoSenha.setHintTextColor(Color.GRAY);
        campoSenha.setTextColor(Color.WHITE);
        campoSenha.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        campoSenha.setPadding(18, 14, 18, 14);
        campoSenha.setBackgroundColor(Color.rgb(35, 35, 35));

        EditText confirmacao = new EditText(this);
        confirmacao.setSingleLine(true);
        confirmacao.setHint("Confirme sua senha");
        confirmacao.setHintTextColor(Color.GRAY);
        confirmacao.setTextColor(Color.WHITE);
        confirmacao.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        confirmacao.setPadding(18, 14, 18, 14);
        confirmacao.setBackgroundColor(Color.rgb(35, 35, 35));

        Button entrar = new Button(this);
        entrar.setText(primeiraVez ? "CRIAR SENHA" : "ENTRAR");
        entrar.setTextColor(Color.BLACK);
        entrar.setTextSize(15);
        entrar.setTypeface(null, Typeface.BOLD);
        entrar.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(255, 202, 5)
            )
        );

        tela.addView(logo);
        tela.addView(titulo);
        tela.addView(descricao);
        tela.addView(campoSenha);

        if (primeiraVez) {
            LinearLayout.LayoutParams margem =
                new LinearLayout.LayoutParams(-1, -2);
            margem.topMargin = 14;
            tela.addView(confirmacao, margem);
        }

        LinearLayout.LayoutParams botaoMargem =
            new LinearLayout.LayoutParams(-1, -2);
        botaoMargem.topMargin = 22;
        tela.addView(entrar, botaoMargem);

        TextView aviso = new TextView(this);
        aviso.setText("Acesso exclusivo ao responsável pelo restaurante");
        aviso.setTextColor(Color.GRAY);
        aviso.setTextSize(12);
        aviso.setGravity(Gravity.CENTER);
        aviso.setPadding(0, 28, 0, 0);
        tela.addView(aviso);

        setContentView(tela);

        entrar.setOnClickListener(v -> {
            String senha = campoSenha.getText().toString();

            try {
                if (senha.length() < 6) {
                    Toast.makeText(this,
                        "A senha precisa ter pelo menos 6 caracteres.",
                        Toast.LENGTH_LONG).show();
                    return;
                }

                if (primeiraVez) {
                    String confirmar = confirmacao.getText().toString();

                    if (!senha.equals(confirmar)) {
                        Toast.makeText(this,
                            "As senhas não são iguais.",
                            Toast.LENGTH_LONG).show();
                        return;
                    }

                    cadastrarSenha(senha);
                    Toast.makeText(this,
                        "Senha cadastrada com sucesso!",
                        Toast.LENGTH_SHORT).show();
                    abrirPainel();

                } else if (conferirSenha(senha)) {
                    abrirPainel();
                } else {
                    campoSenha.setText("");
                    Toast.makeText(this,
                        "Senha incorreta.",
                        Toast.LENGTH_LONG).show();
                }

            } catch (Exception e) {
                Toast.makeText(this,
                    "Erro ao verificar a senha.",
                    Toast.LENGTH_LONG).show();
            }
        });
    }

    private void abrirPainel() {
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setDatabaseEnabled(true);
        webView.setWebViewClient(new WebViewClient());

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> filePathCallback,
                FileChooserParams fileChooserParams
            ) {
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
                        "Não foi possível abrir a galeria.",
                        Toast.LENGTH_LONG).show();
                    return false;
                }

                return true;
            }
        });

        setContentView(webView);
        webView.loadUrl(PAINEL);
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == CODIGO_ARQUIVO && retornoArquivo != null) {
            Uri[] resultado = null;

            if (resultCode == Activity.RESULT_OK && data != null) {
                Uri arquivo = data.getData();
                if (arquivo != null) {
                    resultado = new Uri[]{arquivo};
                }
            }

            retornoArquivo.onReceiveValue(resultado);
            retornoArquivo = null;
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
