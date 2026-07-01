package cxt.robertytocerva.crpn

import org.neo4j.driver.*
import java.time.LocalDate

class Neo4jService {
    private val driver: Driver = GraphDatabase.driver(
        "bolt://localhost:7687",
        AuthTokens.basic("neo4j", "Robe#2004")
    )

    private fun getSession() = driver.session(SessionConfig.forDatabase("certificados"))

    fun getAllCertificados(): List<CertificadoSSL> {
        getSession().use { session ->
            session.run("MERGE (root:Raiz {nombre: 'Certificados'})")
            val result = session.run(
                "MATCH (root:Raiz)-[:TIENE]->(c:CertificadoSSL) " +
                "RETURN c.id AS id, c.dominio AS dominio, c.emisor AS emisor, " +
                "c.fechaEmision AS fechaEmision, c.fechaExpiracion AS fechaExpiracion, " +
                "c.clavePublica AS clavePublica, c.revocado AS revocado"
            )
            return result.list { record ->
                CertificadoSSL(
                    id = record["id"].asString(),
                    dominio = record["dominio"].asString(),
                    emisor = record["emisor"].asString(),
                    fechaEmision = record["fechaEmision"].asLocalDate(),
                    fechaExpiracion = record["fechaExpiracion"].asLocalDate(),
                    clavePublica = record["clavePublica"].asString(),
                    revocado = record["revocado"].asBoolean()
                )
            }
        }
    }

    fun saveCertificado(certificado: CertificadoSSL): CertificadoSSL {
        val id = if (certificado.id.isBlank()) java.util.UUID.randomUUID().toString() else certificado.id
        getSession().use { session ->
            session.run(
                "MATCH (root:Raiz) MERGE (root)-[:TIENE]->(c:CertificadoSSL {id: \$id}) " +
                "SET c.dominio = \$dominio, c.emisor = \$emisor, " +
                "c.fechaEmision = \$fechaEmision, c.fechaExpiracion = \$fechaExpiracion, " +
                "c.clavePublica = \$clavePublica, c.revocado = \$revocado",
                Values.parameters(
                    "id", id,
                    "dominio", certificado.dominio,
                    "emisor", certificado.emisor,
                    "fechaEmision", certificado.fechaEmision,
                    "fechaExpiracion", certificado.fechaExpiracion,
                    "clavePublica", certificado.clavePublica,
                    "revocado", certificado.revocado
                )
            )
        }
        return certificado.copy(id = id)
    }

    fun deleteCertificado(id: String) {
        getSession().use { session ->
            session.run(
                "MATCH (c:CertificadoSSL {id: \$id}) DETACH DELETE c",
                Values.parameters("id", id)
            )
        }
    }

    fun getRelacionesCertificado(certificadoId: String): List<RelacionCertificado> {
        getSession().use { session ->
            val result = session.run(
                "MATCH (c1:CertificadoSSL {id: \$certificadoId})-[r]->(c2:CertificadoSSL) " +
                "WHERE type(r) <> 'TIENE' " +
                "RETURN type(r) AS tipo, c1.id AS certificadoOrigenId, c2.id AS certificadoDestinoId",
                Values.parameters("certificadoId", certificadoId)
            )
            return result.list { record ->
                RelacionCertificado(
                    tipo = record["tipo"].asString(),
                    certificadoOrigenId = record["certificadoOrigenId"].asString(),
                    certificadoDestinoId = record["certificadoDestinoId"].asString()
                )
            }
        }
    }

    fun saveRelacion(relacion: RelacionCertificado): RelacionCertificado {
        val id = if (relacion.id.isBlank()) java.util.UUID.randomUUID().toString() else relacion.id
        getSession().use { session ->
            session.run(
                "MATCH (c1:CertificadoSSL {id: \$origen}), (c2:CertificadoSSL {id: \$destino}) " +
                "MERGE (c1)-[r:${relacion.tipo}]->(c2)",
                Values.parameters(
                    "id", id,
                    "origen", relacion.certificadoOrigenId,
                    "destino", relacion.certificadoDestinoId
                )
            )
        }
        return relacion.copy(id = id)
    }

    fun deleteRelacion(id: String) {
        getSession().use { session ->
            session.run(
                "MATCH ()-[r:RELACIONA {id: \$id}]->() DELETE r",
                Values.parameters("id", id)
            )
        }
    }

    fun getAllCertificadosForRelation(): List<CertificadoSSL> {
        return getAllCertificados()
    }

    fun close() {
        driver.close()
    }
}
