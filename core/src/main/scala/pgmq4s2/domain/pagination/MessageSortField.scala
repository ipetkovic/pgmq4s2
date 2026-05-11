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

package pgmq4s2.domain.pagination

import java.time.{ Instant, ZoneOffset }
import scala.util.Try

sealed abstract class MessageSortField(name: String) {
  override def toString: String = name

  private[pgmq4s2] def columnName: String = this match {
    case MessageSortField.Id         => "msg_id"
    case MessageSortField.EnqueuedAt => "enqueued_at"
    case MessageSortField.VisibleAt  => "vt"
    case MessageSortField.ReadCount  => "read_ct"
    case MessageSortField.LastReadAt => "last_read_at"
  }

  private[pgmq4s2] def parseCursorValue(value: String, tiebreaker: Long): Option[MessageCursor] =
    this match {
      case MessageSortField.Id =>
        Try(value.toLong).toOption.map(MessageCursor.ById(_))
      case MessageSortField.EnqueuedAt | MessageSortField.VisibleAt =>
        Try(Instant.parse(value).atOffset(ZoneOffset.UTC)).toOption
          .map(ts => MessageCursor.ByTimestamp(Some(ts), tiebreaker))
      case MessageSortField.LastReadAt =>
        if (value == "null") Some(MessageCursor.ByTimestamp(None, tiebreaker))
        else
          Try(Instant.parse(value).atOffset(ZoneOffset.UTC)).toOption
            .map(ts => MessageCursor.ByTimestamp(Some(ts), tiebreaker))
      case MessageSortField.ReadCount =>
        Try(value.toInt).toOption.map(MessageCursor.ByInt(_, tiebreaker))
    }

  private[pgmq4s2] def encodeSortValue(msg: InspectedMessage): String =
    this match {
      case MessageSortField.Id         => msg.id.value.toString
      case MessageSortField.EnqueuedAt => msg.enqueuedAt.toInstant.toString
      case MessageSortField.VisibleAt  => msg.visibleAt.toInstant.toString
      case MessageSortField.ReadCount  => msg.readCount.toString
      case MessageSortField.LastReadAt => msg.lastReadAt.fold("null")(_.toInstant.toString)
    }
}

object MessageSortField {
  case object Id extends MessageSortField("Id")
  case object EnqueuedAt extends MessageSortField("EnqueuedAt")
  case object VisibleAt extends MessageSortField("VisibleAt")
  case object ReadCount extends MessageSortField("ReadCount")
  case object LastReadAt extends MessageSortField("LastReadAt")

  val values: List[MessageSortField] = List(Id, EnqueuedAt, VisibleAt, ReadCount, LastReadAt)

  def fromName(name: String): Option[MessageSortField] =
    values.find(_.toString == name)
}
