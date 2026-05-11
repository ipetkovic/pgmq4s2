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

import pgmq4s2.domain.internal.macros.{ IntMacros, StringMacros }

import scala.language.experimental.{ macros => enableMacros }

package object domain {

  implicit class QueueNameInterpolator(val sc: StringContext) extends AnyVal {
    def q(args: Any*): QueueName = macro StringMacros.qImpl
  }

  implicit class RoutingKeyInterpolator(val sc: StringContext) extends AnyVal {
    def rk(args: Any*): RoutingKey = macro StringMacros.rkImpl
  }

  implicit class TopicPatternInterpolator(val sc: StringContext) extends AnyVal {
    def tp(args: Any*): TopicPattern = macro StringMacros.tpImpl
  }

  implicit class IntDelayOps(val n: Int) extends AnyVal {
    def secondsDelay: Delay = macro IntMacros.secondsDelayImpl
    def minutesDelay: Delay = macro IntMacros.minutesDelayImpl
  }

  implicit class IntVisibilityOps(val n: Int) extends AnyVal {
    def secondsVisibility: VisibilityTimeout = macro IntMacros.secondsVisibilityImpl
    def minutesVisibility: VisibilityTimeout = macro IntMacros.minutesVisibilityImpl
  }

  implicit class IntBatchOps(val n: Int) extends AnyVal {
    def messages: BatchSize = macro IntMacros.messagesImpl
  }
}
