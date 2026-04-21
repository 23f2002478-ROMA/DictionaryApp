package com.example.dictionaryapp

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var etWord: EditText
    private lateinit var btnSearch: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var resultLayout: View
    private lateinit var tvWord: TextView
    private lateinit var tvPhonetic: TextView
    private lateinit var tvPartOfSpeech: TextView
    private lateinit var tvDefinition: TextView
    private lateinit var tvExample: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etWord = findViewById(R.id.etWord)
        btnSearch = findViewById(R.id.btnSearch)
        progressBar = findViewById(R.id.progressBar)
        resultLayout = findViewById(R.id.resultLayout)
        tvWord = findViewById(R.id.tvWord)
        tvPhonetic = findViewById(R.id.tvPhonetic)
        tvPartOfSpeech = findViewById(R.id.tvPartOfSpeech)
        tvDefinition = findViewById(R.id.tvDefinition)
        tvExample = findViewById(R.id.tvExample)

        btnSearch.setOnClickListener {
            val word = etWord.text.toString().trim()
            if (word.isEmpty()) {
                Toast.makeText(this, "Please enter a word", Toast.LENGTH_SHORT).show()
            } else {
                fetchMeaning(word)
            }
        }
    }

    private fun fetchMeaning(word: String) {
        progressBar.visibility = View.VISIBLE
        resultLayout.visibility = View.GONE
        btnSearch.isEnabled = false

        thread {
            try {
                val apiUrl = "https://api.dictionaryapi.dev/api/v2/entries/en/$word"
                val url = URL(apiUrl)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                connection.connect()

                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val reader = BufferedReader(
                        InputStreamReader(connection.inputStream)
                    )
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()

                    // Parse JSON response
                    val jsonArray = JSONArray(response.toString())
                    val wordObj = jsonArray.getJSONObject(0)

                    val wordText = wordObj.getString("word")

                    // Get phonetic (may not exist)
                    val phonetic = if (wordObj.has("phonetic"))
                        wordObj.getString("phonetic") else ""

                    // Get first meaning
                    val meaningsArray = wordObj.getJSONArray("meanings")
                    val firstMeaning = meaningsArray.getJSONObject(0)

                    val partOfSpeech = firstMeaning.getString("partOfSpeech")

                    val definitionsArray = firstMeaning.getJSONArray("definitions")
                    val firstDef = definitionsArray.getJSONObject(0)
                    val definition = firstDef.getString("definition")

                    // Example may not exist
                    val example = if (firstDef.has("example"))
                        firstDef.getString("example") else ""

                    runOnUiThread {
                        tvWord.text = wordText.uppercase()
                        tvPhonetic.text = phonetic
                        tvPartOfSpeech.text = partOfSpeech
                        tvDefinition.text = definition

                        if (example.isNotEmpty()) {
                            tvExample.text = "Example: \"$example\""
                            tvExample.visibility = View.VISIBLE
                        } else {
                            tvExample.visibility = View.GONE
                        }

                        resultLayout.visibility = View.VISIBLE
                        progressBar.visibility = View.GONE
                        btnSearch.isEnabled = true
                    }
                } else {
                    runOnUiThread {
                        progressBar.visibility = View.GONE
                        btnSearch.isEnabled = true
                        resultLayout.visibility = View.GONE
                        Toast.makeText(
                            this,
                            "Word not found! Try another word.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                connection.disconnect()

            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    btnSearch.isEnabled = true
                    Toast.makeText(
                        this,
                        "Error: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}