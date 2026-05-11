package pgmq4s2.examples

import pgmq4s2._
import pgmq4s2.domain._
import pgmq4s2.playjson._
import pgmq4s2.syntax._
import play.api.libs.json.{ Json, OFormat }

import scala.concurrent.duration._

case class OrderCreated(orderId: Long, email: String)
object OrderCreated {
  implicit val format: OFormat[OrderCreated] = Json.format[OrderCreated]
}

trait OrderQueue[F[_]] {
  def send(event: OrderCreated): F[MessageId]
  def read(vt: VisibilityTimeout, batchSize: BatchSize): F[List[Message.Inbound.Plain[OrderCreated]]]
}

object OrderQueue {
  def make[F[_]](queue: QueueName, client: PgmqClient[F]): OrderQueue[F] =
    new OrderQueue[F] {
      def send(event: OrderCreated): F[MessageId] = client.send(queue, Message.Outbound.Plain(event))
      def read(vt: VisibilityTimeout, batchSize: BatchSize): F[List[Message.Inbound.Plain[OrderCreated]]] =
        client.read[OrderCreated](queue, vt, batchSize)
    }
}

class OrderService[F[_]: MonadThrow](queue: OrderQueue[F]) {
  def publishAndFetch(event: OrderCreated): F[List[Message.Inbound.Plain[OrderCreated]]] =
    for {
      _ <- queue.send(event)
      messages <- queue.read(30.secondsVisibility, 10.messages)
    } yield messages
}
