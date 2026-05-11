/*
 * Copyright (c) 2026 Matej Cerny
 * Copyright (c) 2026 Ivo Petkovic
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to
 * use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of
 * the Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
 * FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
 * IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN
 * CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package pgmq4s2.it

import _root_.slick.jdbc.PostgresProfile.api._
import cats.effect.IO
import pgmq4s2.Monad
import pgmq4s2.domain._
import pgmq4s2.playjson._
import pgmq4s2.slick._
import play.api.libs.json.{ Json, Reads, Writes }
import weaver.SimpleIOSuite

import scala.concurrent.ExecutionContext

/** End-to-end smoke test: build a composed DBIO action through `pgmq4s2.Monad[PgmqDBIO]` that creates the queue, sends
  * a JSON-encoded message via Slick + Play JSON, reads it back, deletes it and drops the queue, then runs the whole
  * thing under one `db.run`. Requires a running Postgres with the PGMQ extension at
  * jdbc:postgresql://localhost:5432/pgmq.
  */
object SlickPgmqITSuite extends SimpleIOSuite {

  private case class Payload(orderId: Long, amount: Double)
  private object Payload {
    implicit val writes: Writes[Payload] = Json.writes[Payload]
    implicit val reads: Reads[Payload] = Json.reads[Payload]
  }

  private implicit val ec: ExecutionContext = ExecutionContext.global

  private val db: Database = Database.forURL(
    url = "jdbc:postgresql://localhost:5432/pgmq",
    user = "pgmq",
    password = "pgmq",
    driver = "org.postgresql.Driver",
    keepAliveConnection = true
  )

  private val admin = SlickDBIOPgmqAdmin()
  private val client = SlickDBIOPgmqClient()
  private val queueName = QueueName.unsafe("slick-it-roundtrip")

  test("Slick + Play JSON round-trip via PGMQ (composed DBIO)") {
    val payload = Payload(orderId = 42L, amount = 99.95)
    val msg = Message.Outbound.Plain(payload)

    val action: PgmqDBIO[List[Message.Inbound.Plain[Payload]]] = for {
      _ <- admin.dropQueue(queueName)
      _ <- admin.createQueue(queueName)
      sentId <- client.send(queueName, msg)
      received <- client.read[Payload](queueName, 5.secondsVisibility, 1.messages)
      _ <- client.delete(queueName, sentId)
      _ <- admin.dropQueue(queueName)
    } yield received

    IO.fromFuture(IO(db.run(action))).map { received =>
      expect.all(
        received.size == 1,
        received.head.payload == payload
      )
    }
  }

  test("batch methods short-circuit on empty input lists") {
    val emptyQueue = QueueName.unsafe("nonexistent-queue-no-db-call")
    val emptyMessages = List.empty[Message.Outbound.Plain[Payload]]
    val emptyMessagesDelayed = List.empty[Message.Outbound.Plain[Payload]]
    val emptyMessagesWithHeaders = List.empty[Message.Outbound.WithHeaders[Payload, Payload]]
    val emptyIds = List.empty[MessageId]
    val emptyTopicMessages = List.empty[Message.Outbound.Plain[Payload]]

    val action: PgmqDBIO[
      (List[MessageId], List[MessageId], List[MessageId], List[MessageId], List[MessageId], List[TopicMessageId])
    ] = for {
      sent <- client.sendBatch(emptyQueue, emptyMessages)
      sentDelayed <- client.sendBatch(emptyQueue, emptyMessagesDelayed, 5.secondsDelay)
      sentWithHeaders <- client.sendBatch(emptyQueue, emptyMessagesWithHeaders)
      archived <- client.archiveBatch(emptyQueue, emptyIds)
      deleted <- client.deleteBatch(emptyQueue, emptyIds)
      topic <- client.sendBatchTopic(RoutingKey.unsafe("nonexistent.topic"), emptyTopicMessages)
    } yield (sent, sentDelayed, sentWithHeaders, archived, deleted, topic)

    IO.fromFuture(IO(db.run(action))).map { case (sent, sentDelayed, sentWithHeaders, archived, deleted, topic) =>
      expect.all(
        sent.isEmpty,
        sentDelayed.isEmpty,
        sentWithHeaders.isEmpty,
        archived.isEmpty,
        deleted.isEmpty,
        topic.isEmpty
      )
    }
  }
}
