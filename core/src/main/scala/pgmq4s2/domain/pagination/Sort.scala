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

sealed abstract class SortDirection(name: String) {
  override def toString: String = name

  private[pgmq4s2] def flip: SortDirection = this match {
    case SortDirection.Asc  => SortDirection.Desc
    case SortDirection.Desc => SortDirection.Asc
  }

  private[pgmq4s2] def operator: String = this match {
    case SortDirection.Asc  => ">"
    case SortDirection.Desc => "<"
  }

  private[pgmq4s2] def sql: String = this match {
    case SortDirection.Asc  => "ASC"
    case SortDirection.Desc => "DESC"
  }
}

object SortDirection {
  case object Asc extends SortDirection("Asc")
  case object Desc extends SortDirection("Desc")

  val values: List[SortDirection] = List(Asc, Desc)

  def fromName(name: String): Option[SortDirection] =
    values.find(_.toString == name)
}

case class Sort[F](field: F, direction: SortDirection)
