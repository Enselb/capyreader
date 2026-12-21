package com.jocmp.mercury.extractors.generic.content

import com.jocmp.mercury.Mercury
import com.jocmp.mercury.ParseOptions
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Capy Reader B: articles split into sibling blocks, and labelled ad cards
class FragmentedContentTest {
    @Test
    fun `keeps every block of an article split into blocks`() {
        val content = parse(splitArticle)

        assertTrue(content.contains("Les membres d'un forum de pirates"), "opening paragraph")
        assertTrue(content.contains("Un compte nommé Hanot1"), "first block")
        assertTrue(content.contains("Le site FrenchBreaches"), "block after the ad")
        assertTrue(content.contains("Pour l'heure, la commission confirme"), "last block")
        assertTrue(content.contains("Des fiches remontant à 1945"), "heading between blocks")
    }

    @Test
    fun `leaves out the ad card labelled sponsored`() {
        val content = parse(splitArticle)

        assertFalse(content.contains("Sponsorisé"))
        assertFalse(content.contains("Protégez votre entreprise"))
        assertFalse(content.contains("Essayer gratuitement"))
    }

    @Test
    fun `leaves out what surrounds the article`() {
        val content = parse(splitArticle)

        assertFalse(content.contains("Recevez un résumé quotidien"))
        assertFalse(content.contains("Les lecteurs réagissent"))
    }

    @Test
    fun `keeps a paragraph that only mentions advertising`() {
        val content = parse(adSlotArticle)

        assertTrue(content.contains("La publicité ciblée reste le modèle"))
        assertTrue(content.contains("Les régulateurs européens"))
        assertFalse(content.contains(">Publicité<"))
    }

    @Test
    fun `does not merge the next story preloaded on the page`() {
        val content = parse(twoStories)

        assertTrue(content.contains("La première histoire commence"))
        assertFalse(content.contains("La seconde histoire parle"))
    }

    @Test
    fun `does not climb into what surrounds an article in one block`() {
        val content = parse(oneBlockArticle)

        assertTrue(content.contains("Le gouvernement donne un coup de pouce"), "first paragraph")
        assertTrue(content.contains("Selon Matignon, cet arrêté"), "last paragraph")
        assertFalse(content.contains("Activez les notifications"), "pop-up")
        assertFalse(content.contains("Temps de lecture"), "reading time")
        assertFalse(content.contains("Pour sauvegarder cet article"), "share buttons")
        assertFalse(content.contains("Un adolescent de 15 ans"), "video teasers")
    }

    private fun parse(html: String): String {
        val url = "https://www.example.com/actualite-645451-pirate.html"

        return runBlocking { Mercury.parse(url, ParseOptions(html = html)) }.content.orEmpty()
    }

    companion object {
        private fun block(content: String) =
            """
            <div class="grid-default"><div class="row-wrapper row"><div class="slate-content col-slate-12">
            $content
            </div></div></div>
            """.trimIndent()

        // Shape of a Clubic article, December 2026
        private val splitArticle =
            """
            <html><head><title>Un pirate diffuse les données de journalistes</title></head><body>
            <header><nav><a href="/">Accueil</a> <a href="/actualites">Actualités</a></nav>
            <h1>Un pirate diffuse les données de journalistes</h1></header>
            <main><div class="page">
            <article class="main-content editor-content">
            ${block(
                "<p class=\"sc-1 a\"><strong>Les membres d'un forum de pirates peuvent télécharger depuis ce lundi " +
                    "l'adresse, la photo et parfois le pseudonyme de dizaines de milliers de journalistes.</strong></p>",
            )}
            ${block(
                "<p class=\"sc-1 a\">Un compte nommé Hanot1 affirme, dans un message publié ce 21 décembre sur un " +
                    "forum cybercriminel, avoir dérobé la base de la commission, avec ses fiches, ses photos et ses " +
                    "adresses, et la propose désormais à qui veut bien la télécharger.</p>",
            )}
            <div class="grid-default"><div class="row-wrapper row"><div><div class="image-content">
            <picture><img src="https://pic.example.com/carte-de-presse.jpg" width="1600" height="900"></picture>
            </div></div></div></div>
            <div class="grid-default"><div class="row-wrapper row"><div class="slate-content col-slate-12">
            <div class="pv-1 x"><div class="pv-2 y"><a href="https://ads.example.com/go" rel="nofollow">
            <picture><img src="https://pic.example.com/promo.jpg" width="1200" height="437"></picture></a></div>
            <div class="pv-21 z"><div class="pv-22 w"><span class="pv-26 v">Bitdefender</span></div>
            <h3 class="pv-27 u">Protégez votre entreprise gratuitement pendant 30 jours</h3>
            <p class="pv-28 t">Découvrez la suite de sécurité pour les petites entreprises, et protégez votre activité contre les cybermenaces. Aucune coordonnée bancaire requise.</p>
            <div class="pv-29 s"><span class="pv-30 r">Sponsorisé</span>
            <div class="pv-31 q"><a href="https://ads.example.com/try" rel="nofollow">Essayer gratuitement 30 jours</a></div></div>
            </div></div>
            <h2 class="sc-2 b">Des fiches remontant à 1945</h2>
            </div></div></div>
            ${block(
                "<p class=\"sc-1 a\">Le site FrenchBreaches, spécialisé dans les fuites de données, a passé au crible " +
                    "l'intégralité du fichier, soit six gigaoctets de données. Ses équipes ont compté 156 242 " +
                    "enregistrements, des chiffres proches de ceux qu'avance le pirate.</p>" +
                    "<p class=\"sc-1 a\">Le site a trouvé une date de naissance dans plus de la moitié des fiches, et " +
                    "une photo d'identité dans presque toutes, ce qui rend la fuite particulièrement sensible.</p>",
            )}
            ${block(
                "<p class=\"sc-1 a\">D'ordinaire, les escrocs exploitent ce genre de fuite pour monter des " +
                    "tentatives d'hameçonnage, mais les adresses de domicile exposent ici les journalistes à bien " +
                    "plus, comme le rappellent plusieurs syndicats de la profession.</p>" +
                    "<p class=\"sc-1 a\">Pour l'heure, la commission confirme seulement que des investigations sont " +
                    "en cours, et elle se dit en lien avec les autorités compétentes pour mesurer l'étendue des dégâts.</p>",
            )}
            </article>
            <section class="related"><p class="v9 e">Les lecteurs réagissent aussi à ces actualités.</p>
            <a href="/actualite-1.html">Une autre actualité</a></section>
            </div></main>
            <footer><p class="nl">Recevez un résumé quotidien de l'actu technologique.</p></footer>
            </body></html>
            """.trimIndent()

        // Shape of a franceinfo article, December 2026: the body is one block,
        // among lead-ins, buttons and boxes, in a page full of other sections
        private val oneBlockArticle =
            """
            <html><head><title>Les soldes d'hiver seront prolongés d'une semaine</title></head><body>
            <header class="header"><a href="/">franceinfo</a></header>
            <main id="base-page__main-content">
            <div class="dialog web-push-install__popin">
            <p class="dialog__title">Activez les notifications franceinfo et ne manquez rien de l’actualité</p>
            <p>Vous pouvez changer d’avis à tout moment dans les réglages de votre navigateur.</p>
            </div>
            <article id="js--content" class="page-content content content--article">
            <section class="fi-layout-section">
            <div class="fi-article-bloc"><h1 class="c-title">Les soldes d'hiver seront prolongés d'une semaine</h1>
            <p class="c-chapo">Le gouvernement prendra avant Noël un arrêté pour que la période des promotions d'hiver dure cinq semaines au lieu de quatre.</p></div>
            <section class="social-zone c-top-actions"><a href="#">lire dans l'app</a>
            <p class="c-save">Pour sauvegarder cet article, connectez-vous ou créez un compte franceinfo</p></section>
            <div class="fi-article-bloc"><span>Temps de lecture : 1min</span>
            <figure><img src="https://pic.example.com/soldes.jpg" width="1200" height="675"><figcaption>Les soldes d'été à Lyon.</figcaption></figure></div>
            <div class="c-body">
            <p>Le gouvernement donne un coup de pouce aux commerçants. Le Premier ministre a annoncé, lundi 21 décembre, que le ministre du Commerce allait signer avant Noël un arrêté pour prolonger d'une semaine les soldes d'hiver, prévus dès le 6 janvier. Au lieu de durer quatre semaines, cette période de promotion durera donc cinq semaines.</p>
            <p>Selon Matignon, cet arrêté viendra compléter deux circulaires prises ces dernières semaines pour favoriser les ouvertures dominicales et renforcer l'accompagnement des commerçants touchés par les troubles urbains d'octobre et de novembre.</p>
            </div>
            <div class="signature c-bottom-signature">Article rédigé par franceinfo</div>
            </section>
            <section class="fi-layout-section">
            <p class="card__title"><a href="/a.html">Après les manifestations, la course contre la montre des commerçants pour faire revenir les clients</a></p>
            <p class="card__title"><a href="/b.html">Noël : quel est le budget moyen des Français cette année ?</a></p>
            </section>
            <section class="fi-layout-section shuffle-videos">
            <p class="card-shuffle__title">Un adolescent de 15 ans meurt après trois passages aux urgences, et sa famille demande des comptes</p>
            <p class="card-shuffle__title">Jouets spectaculaires : trop beaux pour être vrais, ces cadeaux vendus en ligne déçoivent</p>
            <p class="card-shuffle__title">Un Noël très anglais chez les descendants de Charles Dickens, entre traditions et souvenirs</p>
            </section>
            </article>
            </main>
            <footer class="footer"><p>Tous les soirs, recevez l’essentiel de l’actualité dans votre boîte mail.</p></footer>
            </body></html>
            """.trimIndent()

        private val adSlotArticle =
            """
            <html><head><title>Publicité ciblée</title></head><body>
            <article><h1>Publicité ciblée</h1>
            <div class="content">
            <p>La publicité ciblée reste le modèle économique de la plupart des réseaux sociaux, qui vendent l'attention de leurs utilisateurs à des annonceurs toujours plus nombreux.</p>
            <div class="slot"><span>Publicité</span><div id="gpt-slot-1"></div></div>
            <p>Les régulateurs européens, eux, veulent limiter l'usage des données personnelles, et plusieurs procédures sont déjà en cours contre les grandes plateformes.</p>
            <p>Les plateformes répondent qu'elles respectent le droit, et qu'elles proposent déjà des abonnements sans publicité à ceux qui le souhaitent.</p>
            </div></article>
            </body></html>
            """.trimIndent()

        private val twoStories =
            """
            <html><head><title>Première histoire</title></head><body>
            <div class="stories">
            <article><h1>Première histoire</h1><div class="body">
            <p>La première histoire commence ici, avec un long paragraphe qui raconte, en détail, ce qui s'est passé lundi dans la ville.</p>
            <p>Elle se poursuit avec un deuxième paragraphe, tout aussi long, qui donne la parole aux habitants, aux élus et aux commerçants.</p>
            <p>Un troisième paragraphe, enfin, explique ce qui va se passer ensuite, et quand la prochaine réunion publique aura lieu.</p>
            <p>Un quatrième paragraphe revient sur l'histoire du quartier, ses transformations, et les projets qui n'ont jamais abouti.</p>
            </div></article>
            <article><h1>Seconde histoire</h1><div class="body">
            <p>La seconde histoire parle d'autre chose, avec un long paragraphe sur un sujet qui n'a rien à voir avec le premier.</p>
            <p>Elle continue avec un autre paragraphe, assez long lui aussi, pour que son texte compte comme une vraie histoire.</p>
            <p>Et se termine par un troisième paragraphe, qui conclut, avec quelques détails de plus, cette seconde histoire.</p>
            </div></article>
            </div>
            </body></html>
            """.trimIndent()
    }
}
