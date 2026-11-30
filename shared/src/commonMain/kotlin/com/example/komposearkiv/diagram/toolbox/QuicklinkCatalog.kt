package com.example.komposearkiv.diagram.toolbox

/**
 * Quicklink suggestions (`QUICKLINK` resource semantics from `docs/08-ui-and-resources.md`).
 */
data class QuicklinkSuggestion(
    val id: String,
    val label: String,
    val connectorType: String,
    val stereotype: String = "",
    val targetObjectType: String,
    val targetLabel: String,
    val defaultWidth: Int = 170,
    val defaultHeight: Int = 110,
)

object QuicklinkCatalog {
    fun suggestionsFor(
        diagramType: String,
        sourceObjectType: String,
        targetObjectType: String? = null,
    ): List<QuicklinkSuggestion> {
        val all = when (diagramType) {
            "Use Case" -> when (sourceObjectType) {
                "Actor" -> listOf(
                    QuicklinkSuggestion("ql_uc_assoc", "Associate -> Use Case", "Association", "", "UseCase", "Use Case", 164, 86),
                    QuicklinkSuggestion("ql_actor_gen", "Generalize -> Actor", "Generalization", "", "Actor", "Actor", 84, 108),
                    QuicklinkSuggestion("ql_note", "Note Link -> Note", "NoteLink", "", "Note", "Note", 160, 90),
                )
                "UseCase" -> listOf(
                    QuicklinkSuggestion("ql_include", "Include -> Use Case", "Dependency", "include", "UseCase", "Use Case", 164, 86),
                    QuicklinkSuggestion("ql_extend", "Extend -> Use Case", "Extension", "extend", "UseCase", "Use Case", 164, 86),
                    QuicklinkSuggestion("ql_uc_gen", "Generalize -> Use Case", "Generalization", "", "UseCase", "Use Case", 164, 86),
                    QuicklinkSuggestion("ql_uc_assoc", "Associate -> Actor", "Association", "", "Actor", "Actor", 84, 108),
                    QuicklinkSuggestion("ql_note", "Note Link -> Note", "NoteLink", "", "Note", "Note", 160, 90),
                )
                else -> listOf(
                    QuicklinkSuggestion("ql_assoc", "Associate", "Association", "", "UseCase", "Use Case", 164, 86),
                    QuicklinkSuggestion("ql_note", "Note Link", "NoteLink", "", "Note", "Note", 160, 90),
                )
            }

            "Activity" -> listOf(
                QuicklinkSuggestion("ql_cflow", "Control Flow -> Action", "ControlFlow", "", "Action", "Action", 150, 74),
                QuicklinkSuggestion("ql_dec", "Control Flow -> Decision", "ControlFlow", "", "Decision", "Decision", 64, 64),
                QuicklinkSuggestion("ql_note", "Note Link -> Note", "NoteLink", "", "Note", "Note", 160, 90),
            )

            "Statechart" -> listOf(
                QuicklinkSuggestion("ql_sflow", "Transition -> State", "StateFlow", "", "State", "State", 160, 88),
                QuicklinkSuggestion("ql_note", "Note Link -> Note", "NoteLink", "", "Note", "Note", 160, 90),
            )

            "Component", "Deployment" -> listOf(
                QuicklinkSuggestion("ql_dep", "Dependency -> Component", "Dependency", "", "Component", "Component", 180, 104),
                QuicklinkSuggestion("ql_real", "Realize -> Interface", "Realisation", "", "Interface", "Interface", 170, 104),
                QuicklinkSuggestion("ql_assoc", "Associate -> Node", "Association", "", "Node", "Node", 190, 130),
                QuicklinkSuggestion("ql_note", "Note Link -> Note", "NoteLink", "", "Note", "Note", 160, 90),
            )

            else -> listOf(
                QuicklinkSuggestion("ql_assoc", "Associate -> Class", "Association", "", "Class", "Class", 180, 124),
                QuicklinkSuggestion("ql_gen", "Generalize -> Class", "Generalization", "", "Class", "Class", 180, 124),
                QuicklinkSuggestion("ql_real", "Realize -> Interface", "Realisation", "", "Interface", "Interface", 170, 104),
                QuicklinkSuggestion("ql_agg", "Aggregate -> Class", "Aggregation", "", "Class", "Class", 180, 124),
                QuicklinkSuggestion("ql_dep", "Dependency -> Class", "Dependency", "", "Class", "Class", 180, 124),
                QuicklinkSuggestion("ql_note", "Note Link -> Note", "NoteLink", "", "Note", "Note", 160, 90),
            )
        }

        if (targetObjectType == null) return all
        // When connecting to an existing node, keep matching connector suggestions (or fallback to all unique connector types)
        val exact = all.filter { it.targetObjectType == targetObjectType }
        return exact.ifEmpty { all.distinctBy { "${it.connectorType}:${it.stereotype}" } }
    }
}
