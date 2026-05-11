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

package pgmq4s2.slick

import _root_.slick.jdbc.GetResult
import _root_.slick.jdbc.PostgresProfile.api._
import pgmq4s2._
import pgmq4s2.domain._

import java.time.{ OffsetDateTime, ZoneOffset }
import scala.concurrent.ExecutionContext

class SlickDBIOPgmqAdminBackend extends PgmqAdminBackend[PgmqDBIO] {

  // `.map` on DBIOActions reshapes results; `parasitic` runs the continuation synchronously on
  // the calling thread (slick's session thread) without forking.
  private implicit val parasiticEc: ExecutionContext = ExecutionContext.parasitic

  private implicit val unitGetResult: GetResult[Unit] = GetResult(_ => ())

  private implicit val metricsGetResult: GetResult[(String, Long, Option[Long], Option[Long], Long, OffsetDateTime)] =
    GetResult { r =>
      (
        r.nextString(),
        r.nextLong(),
        r.nextLongOption(),
        r.nextLongOption(),
        r.nextLong(),
        r.nextTimestamp().toInstant.atOffset(ZoneOffset.UTC)
      )
    }

  private implicit val queueInfoGetResult: GetResult[(String, Boolean, Boolean, OffsetDateTime)] =
    GetResult { r =>
      (
        r.nextString(),
        r.nextBoolean(),
        r.nextBoolean(),
        r.nextTimestamp().toInstant.atOffset(ZoneOffset.UTC)
      )
    }

  private implicit val throttleGetResult: GetResult[(String, Int, OffsetDateTime)] =
    GetResult { r =>
      (r.nextString(), r.nextInt(), r.nextTimestamp().toInstant.atOffset(ZoneOffset.UTC))
    }

  def createQueue(queue: String): PgmqDBIO[Unit] =
    sql"SELECT pgmq.create($queue)".as[Unit].head

  def createPartitionedQueue(
      queue: String,
      partitionInterval: String,
      retentionInterval: String
  ): PgmqDBIO[Unit] =
    sql"SELECT pgmq.create_partitioned($queue, $partitionInterval, $retentionInterval)".as[Unit].head

  def dropQueue(queue: String): PgmqDBIO[Boolean] =
    sql"SELECT pgmq.drop_queue($queue)".as[Boolean].head

  def purgeQueue(queue: String): PgmqDBIO[Long] =
    sql"SELECT pgmq.purge_queue($queue)".as[Long].head

  def detachArchive(queue: String): PgmqDBIO[Unit] =
    sql"SELECT pgmq.detach_archive($queue)".as[Unit].head

  def metrics(queue: String): PgmqDBIO[Option[QueueMetrics]] =
    sql"""SELECT queue_name
               , queue_length
               , newest_msg_age_sec
               , oldest_msg_age_sec
               , total_messages
               , scrape_time
            FROM pgmq.metrics($queue)"""
      .as[(String, Long, Option[Long], Option[Long], Long, OffsetDateTime)]
      .headOption
      .map(_.map { case (name, len, newest, oldest, total, scrape) =>
        QueueMetrics(QueueName.trusted(name), len, newest, oldest, total, scrape)
      })

  def metricsAll: PgmqDBIO[List[QueueMetrics]] =
    sql"""SELECT queue_name
               , queue_length
               , newest_msg_age_sec
               , oldest_msg_age_sec
               , total_messages
               , scrape_time
            FROM pgmq.metrics_all()"""
      .as[(String, Long, Option[Long], Option[Long], Long, OffsetDateTime)]
      .map(_.toList.map { case (name, len, newest, oldest, total, scrape) =>
        QueueMetrics(QueueName.trusted(name), len, newest, oldest, total, scrape)
      })

  def listQueues: PgmqDBIO[List[QueueInfo]] =
    sql"""SELECT queue_name
               , is_partitioned
               , is_unlogged
               , created_at
            FROM pgmq.list_queues()"""
      .as[(String, Boolean, Boolean, OffsetDateTime)]
      .map(_.toList.map { case (name, part, unlog, created) =>
        QueueInfo(QueueName.trusted(name), part, unlog, created)
      })

  // Topic management

  def bindTopic(pattern: String, queue: String): PgmqDBIO[Unit] =
    sql"SELECT pgmq.bind_topic($pattern, $queue)".as[Unit].head

  def unbindTopic(pattern: String, queue: String): PgmqDBIO[Boolean] =
    sql"SELECT pgmq.unbind_topic($pattern, $queue)".as[Boolean].head

  def testRouting(routingKey: String): PgmqDBIO[List[(String, String, String)]] =
    sql"""SELECT pattern
               , queue_name
               , compiled_regex
            FROM pgmq.test_routing($routingKey)"""
      .as[(String, String, String)]
      .map(_.toList)

  // Notify insert

  def enableNotifyInsert(queue: String, throttleIntervalMs: Int): PgmqDBIO[Unit] =
    sql"SELECT pgmq.enable_notify_insert($queue, $throttleIntervalMs)".as[Unit].head

  def disableNotifyInsert(queue: String): PgmqDBIO[Unit] =
    sql"SELECT pgmq.disable_notify_insert($queue)".as[Unit].head

  def updateNotifyInsert(queue: String, throttleIntervalMs: Int): PgmqDBIO[Unit] =
    sql"SELECT pgmq.update_notify_insert($queue, $throttleIntervalMs)".as[Unit].head

  def listNotifyInsertThrottles: PgmqDBIO[List[(String, Int, OffsetDateTime)]] =
    sql"""SELECT queue_name
               , throttle_interval_ms
               , last_notified_at
            FROM pgmq.list_notify_insert_throttles()"""
      .as[(String, Int, OffsetDateTime)]
      .map(_.toList)
}
