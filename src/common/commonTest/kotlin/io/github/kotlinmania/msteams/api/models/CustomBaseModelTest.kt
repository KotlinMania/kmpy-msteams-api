package io.github.kotlinmania.msteams.api.models

import kotlin.test.Test
import kotlin.test.assertEquals

class CustomBaseModelTest {
    @Test
    fun validationAndSerializationAliasGeneratorsMatchPython() {
        assertEquals("@type", CustomBaseModel.validationAliasGenerator("at_type"))
        assertEquals("@id", CustomBaseModel.validationAliasGenerator("at_id"))
        assertEquals("from", CustomBaseModel.validationAliasGenerator("from_"))
        assertEquals("aadObjectId", CustomBaseModel.validationAliasGenerator("aad_object_id"))

        assertEquals("@type", CustomBaseModel.serializationAliasGenerator("at_type"))
        assertEquals("from", CustomBaseModel.serializationAliasGenerator("from_"))
        assertEquals("replyToId", CustomBaseModel.serializationAliasGenerator("reply_to_id"))
    }
}
