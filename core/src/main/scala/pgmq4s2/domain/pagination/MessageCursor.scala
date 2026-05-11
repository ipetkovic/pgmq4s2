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

import java.time.OffsetDateTime

private[pgmq4s2] sealed trait MessageCursor {
  def msgId: Long
}

private[pgmq4s2] object MessageCursor {
  case class ById(msgId: Long) extends MessageCursor
  case class ByTimestamp(value: Option[OffsetDateTime], msgId: Long) extends MessageCursor
  case class ByInt(value: Int, msgId: Long) extends MessageCursor

  def fromCursor(
      cursor: Cursor,
      sortField: MessageSortField
  ): Option[(Cursor.Direction, MessageCursor)] =
    for {
      tuple <- Cursor.decode(cursor).toOption
      (direction, fieldName, value, tiebreaker) = tuple
      field <- MessageSortField.fromName(fieldName) if field == sortField
      messageCursor <- field.parseCursorValue(value, tiebreaker)
    } yield (direction, messageCursor)

  def toCursor(
      direction: Cursor.Direction,
      sortField: MessageSortField,
      msg: InspectedMessage
  ): Cursor =
    Cursor.encode(direction, sortField.toString, sortField.encodeSortValue(msg), msg.id.value)
}
