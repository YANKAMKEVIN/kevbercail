# Enclos du berger (kevbercail)

Casse-tête de clôture, façon « Slitherlink » avec des bêtes. On trace une seule clôture fermée le long
des côtés de la grille, de piquet en piquet : tous les moutons dedans, tous les loups dehors. Certaines
cases portent un chiffre : le nombre de leurs côtés que la clôture doit longer. On glisse le doigt le
long des piquets pour clôturer tout un tracé d'un coup (repasser sur une clôture la gomme), ou on touche
un côté pour faire tourner son marquage : clôture, croix (« pas de clôture ici »), libre. Wouri, le
chien de berger, garde le troupeau et commente.

« Enclos du berger » est un nom de travail : le nom public reste à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevbercail/releases/latest/download/kevbercail.apk)

## Le parti pris

Le genre est dominé par des jeux bien faits mais plombés par la publicité. Celui-ci est aussi soigné
et plus juste :

- aucune publicité, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- annuler, l'indice et recommencer sont gratuits et sans limite ;
- une règle enfreinte est montrée sur le plateau avec sa raison (chiffre dépassé, clôture qui se
  ramifie, mouton dehors, loup dedans, morceau de clôture à part), et l'indice explique sa déduction
  (« ce 3 n'a qu'un côté libre », « ce mouton et ce loup sont voisins : la clôture passe entre eux ») ;
- chaque grille a une solution unique, trouvable par déduction sans deviner (le solveur le prouve pour
  les 60 niveaux et le pré du jour, dans les tests) ;
- le premier niveau se gagne en un seul geste : un tour de doigt autour du troupeau ;
- la couleur n'est jamais seule : un chiffre servi reçoit une coche, un chiffre dépassé un point
  d'exclamation, une faute un anneau pointillé, et la palette est vérifiée pour les trois daltonismes.

Contenu : 60 niveaux en 6 prés (les 4 premiers apprennent les règles par l'action, une à la fois :
le tracé, le loup, le compte, la croix), des niveaux sans fin ensuite, un coffre toutes les 10
victoires, des nouveautés annoncées à l'avance (des prés plus grands, le mouton seul où les chiffres
disent tout, les grands parcours à déduire en chaîne), et un pré du jour qui fait grandir une série.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles de la clôture, solveur (preuve d'unicité), générateur, indices expliqués, campagne, sauvegarde, scène animée, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le plateau ne redessine que pendant une animation.
Le solveur raisonne case par case (dedans ou dehors de l'enclos) : relations « même côté / côté opposé »
entre cases voisines, motifs locaux autour des chiffres et des piquets, connexité de l'enclos et du
dehors ; il ne devine qu'en dernier recours et sait compter les solutions. Le générateur fait pousser un
enclos d'un seul tenant, y place moutons et loups, puis retire des chiffres tant que la grille reste
unique et se résout sans deviner, jusqu'à la difficulté visée.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, solveur, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes et écrans de démarrage
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Fredoka et Nunito (SIL Open Font License). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
