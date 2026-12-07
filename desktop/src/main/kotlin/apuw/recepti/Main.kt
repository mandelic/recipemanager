package apuw.recepti

import apuw.recepti.cli.runCli
import apuw.recepti.ui.RecipeApp
import javafx.application.Application

/** Bez argumenata otvara aplikaciju; s argumentima radi kao naredbeni redak (npr. "izvoz čupavci pdf"). */
fun main(args: Array<String>) {
    if (args.isNotEmpty()) {
        runCli(args)
    } else {
        Application.launch(RecipeApp::class.java)
    }
}
