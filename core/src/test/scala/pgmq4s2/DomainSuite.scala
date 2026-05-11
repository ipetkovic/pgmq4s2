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

package pgmq4s2

import pgmq4s2.domain._
import pgmq4s2.domain.pagination._
import weaver.SimpleIOSuite

import scala.concurrent.duration._

/** Runtime smoke tests for the Scala 2.13 domain layer. Compile-time DSL tests live in DslSuite. */
object DomainSuite extends SimpleIOSuite {

  pureTest("QueueName.apply validates and unwraps") {
    val ok = QueueName("valid-queue")
    val bad = QueueName("Invalid")
    expect.all(
      ok.map(_.value) == Right("valid-queue"),
      bad.isLeft
    )
  }

  pureTest("RoutingKey.apply rejects invalid characters") {
    val ok = RoutingKey("orders.eu.created")
    val bad = RoutingKey("has space")
    expect.all(ok.isRight, bad.isLeft)
  }

  pureTest("TopicPattern.apply rejects consecutive stars") {
    expect(TopicPattern("foo.**.bar").isLeft)
  }

  pureTest("BatchSize.apply rejects non-positive values") {
    expect.all(BatchSize(10).isRight, BatchSize(0).isLeft, BatchSize(-1).isLeft)
  }

  pureTest("BatchSize.unsafe and .value round-trip") {
    expect(BatchSize.unsafe(42).value == 42)
  }

  pureTest("Delay.apply allows zero and rejects negatives") {
    expect.all(Delay(0.seconds).isRight, Delay(5.seconds).isRight, Delay((-1).seconds).isLeft)
  }

  pureTest("Delay.toSeconds returns the integer second count") {
    expect(Delay.unsafe(30.seconds).toSeconds == 30)
  }

  pureTest("VisibilityTimeout.Zero is the zero duration") {
    expect(VisibilityTimeout.Zero.toSeconds == 0)
  }

  pureTest("PageSize.Ten and .Fifty predefined values") {
    expect.all(PageSize.Ten.value == 10, PageSize.Fifty.value == 50)
  }

  pureTest("MessageId wraps and unwraps a Long") {
    expect(MessageId(123L).value == 123L)
  }

  pureTest("ThrottleInterval rejects zero") {
    expect.all(ThrottleInterval(0.millis).isLeft, ThrottleInterval(250.millis).isRight)
  }

  pureTest("Sort holds a field and direction") {
    val s = Sort(MessageSortField.Id, SortDirection.Desc)
    expect.all(s.field == MessageSortField.Id, s.direction == SortDirection.Desc)
  }

  pureTest("MessageSortField.fromName round-trips") {
    expect(MessageSortField.fromName("Id") == Some(MessageSortField.Id))
  }

  pureTest("SortDirection.flip alternates Asc and Desc") {
    expect.all(SortDirection.Asc.flip == SortDirection.Desc, SortDirection.Desc.flip == SortDirection.Asc)
  }

  pureTest("Cursor.fromString rejects malformed input") {
    expect(Cursor.fromString("not-a-valid-cursor").isLeft)
  }
}
