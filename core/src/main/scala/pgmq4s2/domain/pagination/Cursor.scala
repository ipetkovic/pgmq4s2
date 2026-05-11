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

import java.util.Base64
import scala.util.Try

final class Cursor private (val value: String) extends AnyVal

object Cursor {

  private[pgmq4s2] sealed trait Direction
  private[pgmq4s2] object Direction {
    case object Forward extends Direction
    case object Backward extends Direction
  }

  private[pgmq4s2] def encode(direction: Direction, sortField: String, sortValue: String, tiebreaker: Long): Cursor = {
    val dir = direction match {
      case Direction.Forward  => "F"
      case Direction.Backward => "B"
    }
    val raw = s"$dir|$sortField|$sortValue|$tiebreaker"
    new Cursor(Base64.getUrlEncoder.withoutPadding.encodeToString(raw.getBytes("UTF-8")))
  }

  private[pgmq4s2] def decode(cursor: Cursor): Either[String, (Direction, String, String, Long)] =
    Try(new String(Base64.getUrlDecoder.decode(cursor.value), "UTF-8")).toEither
      .left.map(e => s"Invalid cursor: ${e.getMessage}")
      .flatMap { string =>
        def tiebreaker(tb: String): Either[String, Long] =
          tb.toLongOption.toRight(s"Invalid cursor: tiebreaker is not a number: $tb")

        string.split("\\|", 4) match {
          case Array("F", field, value, tb) =>
            tiebreaker(tb).map(n => (Direction.Forward, field, value, n))
          case Array("B", field, value, tb) =>
            tiebreaker(tb).map(n => (Direction.Backward, field, value, n))
          case Array(dir, _, _, _) =>
            Left(s"Invalid cursor: invalid direction: $dir")
          case _ =>
            Left("Invalid cursor: invalid format")
        }
      }

  def fromString(s: String): Either[String, Cursor] =
    decode(new Cursor(s)).map(_ => new Cursor(s))
}
