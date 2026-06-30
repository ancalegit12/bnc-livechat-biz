package com.bnc.livechat.server.exception;

import com.bnc.neith.basic.exception.BybException;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.neith.basic.utils.MessageUtil;
import com.byb.api.exception.ErrorCode;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.servlet.NoHandlerFoundException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@ControllerAdvice
public class GlobalExceptionHandlerAdvisor {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandlerAdvisor.class);

	/**
	 * 空指针异常
	 *
	 * @param
	 * @param model
	 * @return
	 */
	@ExceptionHandler(value = {NullPointerException.class})
	@ResponseBody
	public ApiResponse<Void> nullPointerExceptionHandler(Exception e, Model model) {
		log.error(e.getMessage(), e);
		return ApiResponse.error(ErrorCode.NOT_POINTER_EXCEPTION);
	}

	@ExceptionHandler(value = {ArithmeticException.class})
	@ResponseBody
	public ApiResponse<Void> arithmeticExceptionHandler(Exception e) {
		log.error(e.getMessage(), e);
		return ApiResponse.error(ErrorCode.ZERO_EXCEPTION);
	}

	@ExceptionHandler(value = {WebExchangeBindException.class})
	@ResponseBody
	public ApiResponse<Void> webExchangeBindExceptionHandler(WebExchangeBindException e) {
		log.error(e.getMessage(), e);
		return ApiResponse.error(ErrorCode.WEB_EXCHANGE_EXCEPTION);
	}


	/**
	 * 404异常处理
	 */
	@ExceptionHandler(value = NoHandlerFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	@ResponseBody
	public ApiResponse<Void> noHandlerFoundHandler(HttpServletRequest request, NoHandlerFoundException e,
			HttpServletResponse response) {
		log.error(e.getMessage(), e);
		return ApiResponse.error(ErrorCode.URL_NOT_FOUND);

	}

	@ExceptionHandler(value = {MissingServletRequestParameterException.class})
	@ResponseBody
	public ApiResponse<Void> missingServletRequestParameterExceptionHandler(MissingServletRequestParameterException e) {
		log.error(e.getMessage(), e);
		return ApiResponse.error(ErrorCode.MISSING_PARAM, e.getParameterName());
	}


	/**
	 * http media 不支持
	 *
	 * @param e
	 * @return
	 */
	@ExceptionHandler(value = {HttpMediaTypeNotSupportedException.class})
	@ResponseBody
	public ApiResponse<Void> httpMediaTypeNotSupportHandler(Exception e) {
		log.error(e.getMessage(), e);
		return ApiResponse.error(ErrorCode.OTHER_EXCEPTION);
	}

	@ExceptionHandler(value = {Exception.class})
	@ResponseBody
	public ApiResponse<Void> exceptionHandler(Exception e) {
		log.error(e.getMessage(), e);

		if (e instanceof BybException){
			return ApiResponse.error(((BybException) e).getErrCode());
		}

		return ApiResponse.error(ErrorCode.OTHER_EXCEPTION);
	}

	@ExceptionHandler(value = {BindException.class})
	@ResponseBody
	public ApiResponse<Void> bindExceptionHandler(BindException e) {
		FieldError fieldError = e.getFieldError();
		String languageId = RequestWrap.getCommonReq().getLanguageId();

		String code = MessageUtil.getMessage(languageId, fieldError.getCode());
		String fieldName = MessageUtil.getMessage(languageId, fieldError.getField());

		return ApiResponse.error(code, fieldName);
	}

	@ExceptionHandler(value = {MethodArgumentNotValidException.class})
	@ResponseBody
	public ApiResponse<Void> MethodArgumentNotValidExceptionHandler(MethodArgumentNotValidException e) {
		FieldError fieldError = e.getBindingResult().getFieldError();
		String languageId = RequestWrap.getCommonReq().getLanguageId();

		String defaultMessage = fieldError.getDefaultMessage();
		String code;
		if(StringUtils.startsWith(defaultMessage, "m_")) {
			code = StringUtils.replace(defaultMessage, "m_", StringUtils.EMPTY);
		} else {
			code = MessageUtil.getMessage(languageId, fieldError.getCode());
		}
		String fieldName = MessageUtil.getMessage(languageId, fieldError.getField());
		List<String> argumentList = Arrays.stream(Optional.ofNullable(fieldError.getArguments()).orElse(new Object[0]))
				.filter(v -> !(v instanceof DefaultMessageSourceResolvable))
				.map(i -> {
					if (i instanceof MessageSourceResolvable) {
						return ((MessageSourceResolvable)i).getDefaultMessage();
					}
					return i.toString();
				})
				.collect(Collectors.toList());
		argumentList.add(0, fieldName);
		return ApiResponse.error(code, argumentList.toArray());
	}

	@ExceptionHandler(value = {HttpMessageNotReadableException.class})
	@ResponseBody
	public ApiResponse<Void> httpMessageNotReadableExceptionHandler(HttpMessageNotReadableException e) {
		log.error(e.getMessage(), e);
		return ApiResponse.error(ErrorCode.REQUEST_PARAMETER_ERROR, StringUtils.EMPTY);
	}
}
