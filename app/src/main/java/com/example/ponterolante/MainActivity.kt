package com.example.ponterolante

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {

    private lateinit var dbRef: DatabaseReference

    // Potências alinhadas com o NXT (-65 = Subir, +65 = Descer)
    private val POTENCIA_GUINCHO = 65
    private val POTENCIA_CARRINHO = 65

    private var pwrA = 0
    private var pwrB = 0
    private var loopAtivo = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbRef = FirebaseDatabase.getInstance().getReference("ponte_rolante")

        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val indicatorDot = findViewById<View>(R.id.indicatorDot)

        val btnSubir = findViewById<Button>(R.id.btnSubir)
        val btnDescer = findViewById<Button>(R.id.btnDescer)
        val btnEsquerda = findViewById<Button>(R.id.btnEsquerda)
        val btnDireita = findViewById<Button>(R.id.btnDireita)
        val btnLoop = findViewById<Button>(R.id.btnLoop)
        val btnEmergencia = findViewById<Button>(R.id.btnEmergencia)

        // 1. LEITURA EM TEMPO REAL
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val texto = snapshot.child("status_texto").getValue(String::class.java) ?: "Desconectado"
                val conectado = snapshot.child("conectado").getValue(Boolean::class.java) ?: false

                pwrA = snapshot.child("pwr_a").getValue(Int::class.java) ?: 0
                pwrB = snapshot.child("pwr_b").getValue(Int::class.java) ?: 0
                loopAtivo = snapshot.child("loop_ativo").getValue(Boolean::class.java) ?: false

                tvStatus.text = texto

                val corStatus = when {
                    conectado -> "#2ECC71" // Verde
                    texto.contains("ligar", ignoreCase = true) -> "#F1C40F" // Amarelo
                    else -> "#EB5757" // Vermelho
                }

                tvStatus.setTextColor(Color.parseColor(corStatus))
                atualizarIndicador(indicatorDot, corStatus)

                // Destaca visualmente os botões ativos
                destacarBotao(btnSubir, pwrA < 0, "#2980B9")
                destacarBotao(btnDescer, pwrA > 0, "#2980B9")
                destacarBotao(btnEsquerda, pwrB < 0, "#2980B9")
                destacarBotao(btnDireita, pwrB > 0, "#2980B9")
                destacarBotao(btnLoop, loopAtivo, "#9B59B6")
            }

            override fun onCancelled(error: DatabaseError) {
                tvStatus.text = "Erro ao ler Firebase"
                tvStatus.setTextColor(Color.parseColor("#EB5757"))
                atualizarIndicador(indicatorDot, "#EB5757")
            }
        })

        // 2. ENVIO DE COMANDOS AO CLICAR NOS BOTÕES
        btnSubir.setOnClickListener {
            val novoA = if (pwrA == -POTENCIA_GUINCHO) 0 else -POTENCIA_GUINCHO
            dbRef.updateChildren(mapOf("pwr_a" to novoA, "loop_ativo" to false))
        }

        btnDescer.setOnClickListener {
            val novoA = if (pwrA == POTENCIA_GUINCHO) 0 else POTENCIA_GUINCHO
            dbRef.updateChildren(mapOf("pwr_a" to novoA, "loop_ativo" to false))
        }

        btnEsquerda.setOnClickListener {
            val novoB = if (pwrB == -POTENCIA_CARRINHO) 0 else -POTENCIA_CARRINHO
            dbRef.updateChildren(mapOf("pwr_b" to novoB, "loop_ativo" to false))
        }

        btnDireita.setOnClickListener {
            val novoB = if (pwrB == POTENCIA_CARRINHO) 0 else POTENCIA_CARRINHO
            dbRef.updateChildren(mapOf("pwr_b" to novoB, "loop_ativo" to false))
        }

        btnLoop.setOnClickListener {
            dbRef.child("loop_ativo").setValue(!loopAtivo)
        }

        btnEmergencia.setOnClickListener {
            dbRef.updateChildren(
                mapOf(
                    "pwr_a" to 0,
                    "pwr_b" to 0,
                    "loop_ativo" to false
                )
            )
        }
    }

    private fun atualizarIndicador(view: View, colorHex: String) {
        val drawable = GradientDrawable()
        drawable.shape = GradientDrawable.OVAL
        drawable.setColor(Color.parseColor(colorHex))
        view.background = drawable
    }

    private fun destacarBotao(botao: Button, ativo: Boolean, corAtivoHex: String) {
        val cor = if (ativo) corAtivoHex else "#34384D"
        botao.backgroundTintList = ColorStateList.valueOf(Color.parseColor(cor))
    }
}