package com.example.komposearkiv.diagram.toolbox

import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str

/**
 * Relationship preset options for Conceptual Chen ER (`Chen ER`) and Physical ERD (`Data Modeling` / Crow's Foot).
 */
internal object ChenAndErConnectorPresets {

    fun chenOptions(
        sourceObjectType: String?,
        targetObjectType: String?,
        lang: AppLanguage,
    ): List<ConnectorRelationshipOption> {
        // 1. Antenna stem connected to a ChenAttribute dot (○ / ●)
        if (sourceObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
            targetObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
        ) {
            return listOf(
                ConnectorRelationshipOption(
                    id = "chen_attr_stem",
                    label = lang.str("tb_chen_attr_link_label"),
                    matcher = { true },
                    transformer = { base ->
                        base.copy(
                            connectorType = ChenErGeometry.CONN_CHEN_ATTR_LINK,
                            stereotype = "",
                            name = "",
                            sourceCard = "",
                            destCard = "",
                            destIsNavigable = false,
                            direction = "Unspecified",
                        )
                    },
                ),
            )
        }

        // 2. Branch connected to an inverted Specialization triangle (▽)
        if (sourceObjectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
            targetObjectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
        ) {
            return listOf(
                ConnectorRelationshipOption(
                    id = "chen_spec_branch",
                    label = lang.str("tb_chen_spec_link_label"),
                    matcher = { true },
                    transformer = { base ->
                        base.copy(
                            connectorType = ChenErGeometry.CONN_CHEN_SPEC_LINK,
                            stereotype = "",
                            sourceCard = "",
                            destCard = "",
                            destIsNavigable = false,
                            direction = "Unspecified",
                        )
                    },
                ),
            )
        }

        // 3. Entity <-> Diamond (or Entity <-> Entity) participation variants
        val participationCards = listOf(
            Triple("chen_1n", lang.str("tb_chen_link_1n_label"), "(1,n)"),
            Triple("chen_0n", lang.str("tb_chen_link_0n_label"), "(0,n)"),
            Triple("chen_11", lang.str("tb_chen_link_11_label"), "(1,1)"),
            Triple("chen_01", lang.str("tb_chen_link_01_label"), "(0,1)"),
            Triple("chen_plain", lang.str("tb_chen_link_plain_label"), ""),
        ).map { (id, label, card) ->
            ConnectorRelationshipOption(
                id = id,
                label = label,
                matcher = { c ->
                    c.connectorType == ChenErGeometry.CONN_CHEN_LINK &&
                        c.destCard.ifBlank { c.sourceCard }.trim().equals(card, ignoreCase = true)
                },
                transformer = { base ->
                    base.copy(
                        connectorType = ChenErGeometry.CONN_CHEN_LINK,
                        stereotype = "",
                        sourceCard = "",
                        destCard = card,
                        sourceIsNavigable = false,
                        destIsNavigable = false,
                        direction = "Unspecified",
                    )
                },
            )
        }

        val bothEntities = sourceObjectType == ChenErGeometry.OBJ_CHEN_ENTITY &&
            targetObjectType == ChenErGeometry.OBJ_CHEN_ENTITY
        return if (bothEntities) {
            participationCards + ConnectorRelationshipOption(
                id = "chen_direct_spec",
                label = lang.str("tb_chen_spec_link_label"),
                matcher = { it.connectorType == ChenErGeometry.CONN_CHEN_SPEC_LINK },
                transformer = { base ->
                    base.copy(
                        connectorType = ChenErGeometry.CONN_CHEN_SPEC_LINK,
                        stereotype = "",
                        sourceCard = "",
                        destCard = "",
                        destIsNavigable = false,
                        direction = "Unspecified",
                    )
                },
            )
        } else {
            participationCards
        }
    }

    fun physicalErOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "er_1n",
            label = UmlTerminology.connectorTypeLabel("EROneToMany", "", lang),
            matcher = { c ->
                c.connectorType == "EROneToMany" &&
                    !(c.sourceCard.trim() == "1" && c.destCard.trim() == "0..*")
            },
            transformer = { base ->
                base.copy(
                    connectorType = "EROneToMany",
                    stereotype = "",
                    sourceCard = "1",
                    destCard = "1..*",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "er_0n",
            label = UmlTerminology.connectorTypeLabel("ERZeroToMany", "", lang),
            matcher = { c ->
                c.connectorType == "ERZeroToMany" ||
                    (c.connectorType == "EROneToMany" && c.sourceCard.trim() == "1" && c.destCard.trim() == "0..*")
            },
            transformer = { base ->
                base.copy(
                    connectorType = "ERZeroToMany",
                    stereotype = "",
                    sourceCard = "1",
                    destCard = "0..*",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "er_11",
            label = UmlTerminology.connectorTypeLabel("EROneToOne", "", lang),
            matcher = { it.connectorType == "EROneToOne" },
            transformer = { base ->
                base.copy(
                    connectorType = "EROneToOne",
                    stereotype = "",
                    sourceCard = "1",
                    destCard = "0..1",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "er_mn",
            label = UmlTerminology.connectorTypeLabel("ERManyToMany", "", lang),
            matcher = { it.connectorType == "ERManyToMany" },
            transformer = { base ->
                base.copy(
                    connectorType = "ERManyToMany",
                    stereotype = "",
                    sourceCard = "0..*",
                    destCard = "0..*",
                )
            },
        ),
    )
}
