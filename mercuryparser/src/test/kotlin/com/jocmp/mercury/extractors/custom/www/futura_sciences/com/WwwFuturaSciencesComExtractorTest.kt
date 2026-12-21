@file:Suppress("ktlint:standard:package-name")

package com.jocmp.mercury.extractors.custom.www.futura_sciences.com

import com.jocmp.mercury.Mercury
import com.jocmp.mercury.ParseOptions
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WwwFuturaSciencesComExtractorTest {
    @Test
    fun `keeps the article body`() {
        assertTrue(content.contains("le jour croit du saut d'une puce"))
        assertTrue(content.contains("En 1582, ce décalage a été corrigé"))
    }

    @Test
    fun `keeps the opening paragraph`() {
        assertTrue(content.contains("Le jour le plus court de l'année"))
        assertTrue(content.indexOf("Le jour le plus court") < content.indexOf("le jour croit du saut"))
    }

    @Test
    fun `cleans insets that tease another article`() {
        assertFalse(content.contains("Ces vieux dictons météo"))
        assertFalse(content.contains("Lire la suite"))
    }

    @Test
    fun `cleans the video teaser`() {
        assertFalse(content.contains("Cela vous intéressera aussi"))
        assertFalse(content.contains("[EN VIDÉO]"))
    }

    companion object {
        // Shape of the December 2026 article layout
        private val html =
            """
            <html><head><title>Sainte-Luce</title></head><body>
            <section class="container grid"><div class="col-sm-12 col-xl-10">
            <div class="single-chapo h4"><p>Le jour le plus court de l'année tombe ce lundi, et un vieux dicton prétend que les jours rallongent dès la Sainte-Luce.</p></div>
            </div></section>
            <section class="container grid"><div class="col-sm-12 col-lg-8">
            <div class="section single-content">
              <div class="smalk-ads"></div>
              <p class="h4">Cela vous intéressera aussi</p>
              <div class="col-sm-12 article article-video"><p class="article-title">[EN VIDÉO] Stonehenge</p></div>
              <p>À la Sainte-Luce, le jour croit du saut d'une puce...</p>
              <p>Le dicton remonte au XIVe siècle et le premier réflexe du savant moderne, c'est de le regarder de haut.</p>
              <p><article class="article article-seemore article-seemore-synopsis">
                <figure class="article-img"><img src="https://cdn8.futura-sciences.com/s320/images/dictons.jpg" width="320" height="320"></figure>
                <div class="article-details">
                  <a href="/planete/questions-reponses/dictons-23085/" class="article-link article-title">Ces vieux dictons météo peuvent-ils vraiment prédire le temps ?</a>
                  <p>A chaque saison correspond un dicton météo... <span class="underline">Lire la suite</span></p>
                </div>
              </article></p>
              <p>En 1582, ce décalage a été corrigé. En France, dix jours ont finalement été supprimés du calendrier.</p>
            </div>
            </div></section>
            </body></html>
            """.trimIndent()

        private val content: String by lazy {
            val uri = "https://www.futura-sciences.com/sciences/actualites/solstice-hiver-sainte-luce-140121/"

            runBlocking { Mercury.parse(uri, ParseOptions(html = html)) }.content.orEmpty()
        }
    }
}
