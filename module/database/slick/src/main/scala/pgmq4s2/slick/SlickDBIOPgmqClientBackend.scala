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

import java.time.ZoneOffset
import scala.concurrent.ExecutionContext

class SlickDBIOPgmqClientBackend extends PgmqClientBackend[PgmqDBIO] {

  // `.map` on DBIOActions reshapes results (read/pop/...); `parasitic` runs the continuation
  // synchronously on the calling thread (slick's session thread) without forking.
  private implicit val ec: ExecutionContext = ExecutionContext.global

  private implicit val rawMessageGetResult: GetResult[RawMessage] = GetResult { r =>
    RawMessage(
      r.nextLong(),
      r.nextInt(),
      r.nextTimestamp().toInstant.atOffset(ZoneOffset.UTC),
      r.nextTimestampOption().map(_.toInstant.atOffset(ZoneOffset.UTC)),
      r.nextTimestamp().toInstant.atOffset(ZoneOffset.UTC),
      r.nextString(),
      r.nextStringOption()
    )
  }

  // Publishing

  def send(queue: String, body: String): PgmqDBIO[Long] =
    sql"SELECT pgmq.send($queue, #${"'" + body.replace("'", "''") + "'"}::jsonb)".as[Long].head

  def send(queue: String, body: String, delay: Int): PgmqDBIO[Long] =
    sql"SELECT pgmq.send($queue, #${"'" + body.replace("'", "''") + "'"}::jsonb, $delay)".as[Long].head

  def send(queue: String, body: String, headers: String): PgmqDBIO[Long] =
    sql"SELECT pgmq.send($queue, #${"'" + body.replace("'", "''") + "'"}::jsonb, #${"'" + headers.replace("'", "''") + "'"}::jsonb)"
      .as[Long]
      .head

  def send(queue: String, body: String, headers: String, delay: Int): PgmqDBIO[Long] =
    sql"SELECT pgmq.send($queue, #${"'" + body.replace("'", "''") + "'"}::jsonb, #${"'" + headers.replace("'", "''") + "'"}::jsonb, $delay)"
      .as[Long]
      .head

  def sendBatch(queue: String, bodies: List[String]): PgmqDBIO[List[Long]] =
    if (bodies.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val arr = conn.createArrayOf("jsonb", bodies.toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.send_batch(?, ?)")
        ps.setString(1, queue)
        ps.setArray(2, arr)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[Long]
        while (rs.next()) buf += rs.getLong(1)
        rs.close()
        ps.close()
        buf.result()
      }

  def sendBatch(queue: String, bodies: List[String], delay: Int): PgmqDBIO[List[Long]] =
    if (bodies.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val arr = conn.createArrayOf("jsonb", bodies.toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.send_batch(?, ?, ?)")
        ps.setString(1, queue)
        ps.setArray(2, arr)
        ps.setInt(3, delay)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[Long]
        while (rs.next()) buf += rs.getLong(1)
        rs.close()
        ps.close()
        buf.result()
      }

  def sendBatch(queue: String, bodies: List[String], headers: List[String]): PgmqDBIO[List[Long]] =
    if (bodies.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val bodyArr = conn.createArrayOf("jsonb", bodies.toArray)
        val hdrArr = conn.createArrayOf("jsonb", headers.toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.send_batch(?, ?, ?)")
        ps.setString(1, queue)
        ps.setArray(2, bodyArr)
        ps.setArray(3, hdrArr)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[Long]
        while (rs.next()) buf += rs.getLong(1)
        rs.close()
        ps.close()
        buf.result()
      }

  def sendBatch(
      queue: String,
      bodies: List[String],
      headers: List[String],
      delay: Int
  ): PgmqDBIO[List[Long]] =
    if (bodies.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val bodyArr = conn.createArrayOf("jsonb", bodies.toArray)
        val hdrArr = conn.createArrayOf("jsonb", headers.toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.send_batch(?, ?, ?, ?)")
        ps.setString(1, queue)
        ps.setArray(2, bodyArr)
        ps.setArray(3, hdrArr)
        ps.setInt(4, delay)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[Long]
        while (rs.next()) buf += rs.getLong(1)
        rs.close()
        ps.close()
        buf.result()
      }

  // Consuming

  def read(queue: String, vt: Int, qty: Int): PgmqDBIO[List[RawMessage]] =
    sql"""SELECT msg_id
               , read_ct
               , enqueued_at
               , last_read_at
               , vt
               , message::text
               , headers::text
            FROM pgmq.read($queue, $vt, $qty)"""
      .as[RawMessage]
      .map(_.toList)

  def pop(queue: String): PgmqDBIO[Option[RawMessage]] =
    sql"""SELECT msg_id
               , read_ct
               , enqueued_at
               , last_read_at
               , vt
               , message::text
               , headers::text
            FROM pgmq.pop($queue)"""
      .as[RawMessage]
      .headOption

  // Lifecycle

  def archive(queue: String, msgId: Long): PgmqDBIO[Boolean] =
    sql"SELECT pgmq.archive($queue, $msgId)".as[Boolean].head

  def archiveBatch(queue: String, msgIds: List[Long]): PgmqDBIO[List[Long]] =
    if (msgIds.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val arr = conn.createArrayOf("bigint", msgIds.map(Long.box).toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.archive(?, ?)")
        ps.setString(1, queue)
        ps.setArray(2, arr)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[Long]
        while (rs.next()) buf += rs.getLong(1)
        rs.close()
        ps.close()
        buf.result()
      }

  def delete(queue: String, msgId: Long): PgmqDBIO[Boolean] =
    sql"SELECT pgmq.delete($queue, $msgId)".as[Boolean].head

  def deleteBatch(queue: String, msgIds: List[Long]): PgmqDBIO[List[Long]] =
    if (msgIds.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val arr = conn.createArrayOf("bigint", msgIds.map(Long.box).toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.delete(?, ?)")
        ps.setString(1, queue)
        ps.setArray(2, arr)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[Long]
        while (rs.next()) buf += rs.getLong(1)
        rs.close()
        ps.close()
        buf.result()
      }

  def setVisibilityTimeout(queue: String, msgId: Long, vtOffset: Int): PgmqDBIO[Option[RawMessage]] =
    sql"""SELECT msg_id
               , read_ct
               , enqueued_at
               , last_read_at
               , vt
               , message::text
               , headers::text
            FROM pgmq.set_vt($queue, $msgId, $vtOffset)"""
      .as[RawMessage]
      .headOption

  // Topic publishing

  def sendTopic(routingKey: String, body: String): PgmqDBIO[Int] =
    sql"SELECT pgmq.send_topic($routingKey, #${"'" + body.replace("'", "''") + "'"}::jsonb)".as[Int].head

  def sendTopic(routingKey: String, body: String, delay: Int): PgmqDBIO[Int] =
    sql"SELECT pgmq.send_topic($routingKey, #${"'" + body.replace("'", "''") + "'"}::jsonb, $delay)".as[Int].head

  def sendTopic(routingKey: String, body: String, headers: String, delay: Int): PgmqDBIO[Int] =
    sql"SELECT pgmq.send_topic($routingKey, #${"'" + body.replace("'", "''") + "'"}::jsonb, #${"'" + headers.replace("'", "''") + "'"}::jsonb, $delay)"
      .as[Int]
      .head

  def sendBatchTopic(routingKey: String, bodies: List[String]): PgmqDBIO[List[(String, Long)]] =
    if (bodies.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val arr = conn.createArrayOf("jsonb", bodies.toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.send_batch_topic(?, ?)")
        ps.setString(1, routingKey)
        ps.setArray(2, arr)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[(String, Long)]
        while (rs.next()) buf += ((rs.getString(1), rs.getLong(2)))
        rs.close()
        ps.close()
        buf.result()
      }

  def sendBatchTopic(routingKey: String, bodies: List[String], delay: Int): PgmqDBIO[List[(String, Long)]] =
    if (bodies.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val arr = conn.createArrayOf("jsonb", bodies.toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.send_batch_topic(?, ?, ?)")
        ps.setString(1, routingKey)
        ps.setArray(2, arr)
        ps.setInt(3, delay)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[(String, Long)]
        while (rs.next()) buf += ((rs.getString(1), rs.getLong(2)))
        rs.close()
        ps.close()
        buf.result()
      }

  def sendBatchTopic(
      routingKey: String,
      bodies: List[String],
      headers: List[String]
  ): PgmqDBIO[List[(String, Long)]] =
    if (bodies.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val bodyArr = conn.createArrayOf("jsonb", bodies.toArray)
        val hdrArr = conn.createArrayOf("jsonb", headers.toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.send_batch_topic(?, ?, ?)")
        ps.setString(1, routingKey)
        ps.setArray(2, bodyArr)
        ps.setArray(3, hdrArr)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[(String, Long)]
        while (rs.next()) buf += ((rs.getString(1), rs.getLong(2)))
        rs.close()
        ps.close()
        buf.result()
      }

  def sendBatchTopic(
      routingKey: String,
      bodies: List[String],
      headers: List[String],
      delay: Int
  ): PgmqDBIO[List[(String, Long)]] =
    if (bodies.isEmpty) DBIO.successful(Nil)
    else
      SimpleDBIO { session =>
        val conn = session.connection
        val bodyArr = conn.createArrayOf("jsonb", bodies.toArray)
        val hdrArr = conn.createArrayOf("jsonb", headers.toArray)
        val ps = conn.prepareStatement("SELECT * FROM pgmq.send_batch_topic(?, ?, ?, ?)")
        ps.setString(1, routingKey)
        ps.setArray(2, bodyArr)
        ps.setArray(3, hdrArr)
        ps.setInt(4, delay)
        val rs = ps.executeQuery()
        val buf = List.newBuilder[(String, Long)]
        while (rs.next()) buf += ((rs.getString(1), rs.getLong(2)))
        rs.close()
        ps.close()
        buf.result()
      }
}
