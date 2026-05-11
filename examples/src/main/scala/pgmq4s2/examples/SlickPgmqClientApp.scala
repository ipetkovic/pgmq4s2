package pgmq4s2.examples

import _root_.slick.jdbc.PostgresProfile.api._
import pgmq4s2.Monad
import pgmq4s2.domain._
import pgmq4s2.playjson._
import pgmq4s2.slick._

import scala.concurrent.duration._
import scala.concurrent.{ Await, ExecutionContext }

object SlickPgmqClientApp {
  def main(args: Array[String]): Unit = {
    implicit val ec: ExecutionContext = ExecutionContext.global

    val queue = q"orders_slick"
    val event = OrderCreated(2L, "dev@example.com")

    val db = Database.forURL(
      url = "jdbc:postgresql://localhost:5432/pgmq",
      user = "pgmq",
      password = "pgmq",
      driver = "org.postgresql.Driver"
    )

    val client = SlickDBIOPgmqClient()
    val admin = SlickDBIOPgmqAdmin()

    // Build a single composed DBIO via `pgmq4s2.Monad[PgmqDBIO]`.
    // Plain `for`-comprehensions use slick's `flatMap` method, which can't infer the effect
    // parameter when it's `Nothing`; the Monad instance goes through our explicit `SlickInstances`.
    val M = Monad[PgmqDBIO]
    val action: PgmqDBIO[List[Message.Inbound.Plain[OrderCreated]]] =
      for {
        _ <- admin.createQueue(queue)
        _ <- client.send(queue, Message.Outbound.Plain(event))
        r <- client.read[OrderCreated](queue, 30.secondsVisibility, 10.messages)
      } yield r

    val messages = Await.result(db.run(action), 10.seconds)
    println(s"slick read: ${messages.map(_.payload)}")
  }
}
